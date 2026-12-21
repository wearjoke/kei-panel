"""Хост для запуска бота внутри приложения.

Код бота НЕ меняется: файл bot.py запускается как __main__ из папки бота. Хост лишь
  * кладёт секреты в переменные окружения (на диск они не попадают);
  * направляет stdout/stderr и logging в run/console.log (терминал приложения) с маскировкой секретов;
  * позволяет корректно остановить asyncio-цикл бота;
  * раз в 30 с пишет run/status.json (пинг, нейросети) через sysstatus.py бота, если он есть.
"""
import asyncio
import json
import logging
import os
import re
import runpy
import sys
import threading
import time
import traceback

_state = {"loop": None, "task": None}
_stop = threading.Event()
_secrets: list = []
_TOKEN_RE = re.compile(r"\d{6,}:[A-Za-z0-9_-]{30,}")
_patched = False
_orig_add = logging.Logger.addHandler
_console_handler = None


def _redact(s: str) -> str:
    for v in _secrets:
        s = s.replace(v, "***")
    return _TOKEN_RE.sub("<token>", s)


class _Console:
    """Файловый поток с построчной записью и маскировкой секретов."""
    encoding = "utf-8"

    def __init__(self, path: str):
        self._f = open(path, "a", encoding="utf-8", errors="replace", buffering=1)
        self._lock = threading.Lock()

    def write(self, s):
        if not isinstance(s, str):
            s = str(s)
        if s:
            with self._lock:
                self._f.write(_redact(s))
        return len(s)

    def flush(self):
        with self._lock:
            self._f.flush()

    def isatty(self):
        return False


class _ConsoleHandler(logging.StreamHandler):
    pass


def _rotate(path: str, limit: int = 1_500_000, keep: int = 400_000) -> None:
    try:
        if os.path.getsize(path) > limit:
            with open(path, "rb") as f:
                f.seek(-keep, os.SEEK_END)
                tail = f.read()
            tail = tail[tail.find(b"\n") + 1:]
            with open(path, "wb") as f:
                f.write(tail)
    except OSError:
        pass


def _patch() -> None:
    global _patched
    if _patched:
        return
    _patched = True

    orig_fmt = logging.Formatter.format
    logging.Formatter.format = lambda self, rec: _redact(orig_fmt(self, rec))

    def add_handler(self, h):
        # консольные StreamHandler бота не нужны: весь вывод идёт через наш обработчик
        if type(h) is logging.StreamHandler:
            return
        _orig_add(self, h)

    logging.Logger.addHandler = add_handler

    def run(main, *, debug=None, **kwargs):
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        task = loop.create_task(main)
        _state["loop"], _state["task"] = loop, task
        try:
            return loop.run_until_complete(task)
        finally:
            try:
                pending = [t for t in asyncio.all_tasks(loop) if not t.done()]
                for t in pending:
                    t.cancel()
                if pending:
                    loop.run_until_complete(asyncio.gather(*pending, return_exceptions=True))
                loop.run_until_complete(loop.shutdown_asyncgens())
            except Exception:
                pass
            loop.close()     # не ждём зависшие потоки long polling
            _state["loop"] = _state["task"] = None
            asyncio.set_event_loop(None)

    asyncio.run = run


def _setup_logging(console) -> None:
    global _console_handler
    root = logging.getLogger()
    for h in list(root.handlers):
        if h is not _console_handler:
            root.removeHandler(h)
            try:
                h.close()
            except Exception:
                pass
    if _console_handler is None:
        h = _ConsoleHandler(console)
        h.setLevel(logging.INFO)
        h.setFormatter(logging.Formatter("%(asctime)s %(levelname)s %(name)s: %(message)s", "%d.%m %H:%M:%S"))
        _orig_add(root, h)
        _console_handler = h
    else:
        _console_handler.setStream(console)
    root.setLevel(logging.INFO)


def _write_json(path: str, data: dict) -> None:
    tmp = path + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False)
    os.replace(tmp, path)


def _status_loop(run_dir: str) -> None:
    started = time.time()
    ai, last_ai = [], 0.0
    if _stop.wait(3):
        return
    while not _stop.is_set():
        d = {"ts": time.time(), "started": started}
        try:
            import sysstatus
            d["ping"] = sysstatus.ping_telegram()
            if not ai or time.time() - last_ai > 180:
                ai = [{"name": n, "ok": bool(ok), "ms": ms} for n, ok, ms in sysstatus.check_all_ai()]
                last_ai = time.time()
            d["ai"] = ai
        except Exception as e:      # status-модуля нет или он сломан — не страшно
            d["error"] = type(e).__name__
        try:
            _write_json(os.path.join(run_dir, "status.json"), d)
        except OSError:
            pass
        _stop.wait(30)


def run(bot_dir: str, env_json: str, run_dir: str) -> str:
    """Блокирующий запуск бота. Возвращает причину завершения."""
    global _secrets
    env = json.loads(env_json)
    os.environ.update(env)
    _secrets = [v for k, v in env.items() if v and len(v) >= 6 and re.search(r"TOKEN|KEY|SECRET|PASS", k)]
    _stop.clear()

    log_path = os.path.join(run_dir, "console.log")
    _rotate(log_path)
    console = _Console(log_path)
    sys.stdout = sys.stderr = console
    _patch()
    _setup_logging(console)

    os.chdir(bot_dir)
    if bot_dir not in sys.path:
        sys.path.insert(0, bot_dir)
    prefix = bot_dir + os.sep
    for name, mod in list(sys.modules.items()):          # свежий код после обновления/отката
        f = getattr(mod, "__file__", None)
        if f and f.startswith(prefix):
            sys.modules.pop(name, None)

    threading.Thread(target=_status_loop, args=(run_dir,), daemon=True).start()
    print("— запуск бота —", flush=True)
    result = "завершён"
    try:
        sys.argv = ["bot.py"]
        runpy.run_path(os.path.join(bot_dir, "bot.py"), run_name="__main__")
    except (asyncio.CancelledError, KeyboardInterrupt):
        result = "остановлен"
    except SystemExit as e:
        result = f"выход: {e.code}"
    except BaseException as e:
        traceback.print_exc()
        result = f"ошибка: {type(e).__name__}: {_redact(str(e))[:200]}"
    finally:
        _stop.set()
    print(f"— бот {result} —", flush=True)
    return result


def run_script(bot_dir: str, target: str, args: str, env_json: str) -> str:
    """Запускает python-файл из папки бота (тот, что вызывает его .sh-скрипт, например status.py) и возвращает вывод.
    Работает в процессе интерфейса, отдельно от процесса бота; секреты в выводе маскируются."""
    import contextlib
    import io
    import shlex
    global _secrets
    env = json.loads(env_json)
    os.environ.update(env)
    os.environ["COLUMNS"] = "50"   # узко: логотип выводится сверху, строки статуса — под ним
    _secrets = [v for k, v in env.items() if v and len(v) >= 6 and re.search(r"TOKEN|KEY|SECRET|PASS", k)]
    path = os.path.realpath(os.path.join(bot_dir, target))
    if not path.startswith(os.path.realpath(bot_dir) + os.sep) or not os.path.isfile(path):
        return "Файл не найден: " + target
    os.chdir(bot_dir)
    if bot_dir not in sys.path:
        sys.path.insert(0, bot_dir)
    prefix = bot_dir + os.sep
    for name, mod in list(sys.modules.items()):          # всегда свежий код и свежие переменные окружения
        f = getattr(mod, "__file__", None)
        if f and f.startswith(prefix):
            sys.modules.pop(name, None)
    buf = io.StringIO()
    old_argv = sys.argv
    sys.argv = [path] + shlex.split(args or "")
    try:
        with contextlib.redirect_stdout(buf), contextlib.redirect_stderr(buf):
            runpy.run_path(path, run_name="__main__")
    except SystemExit:
        pass
    except BaseException:
        buf.write(traceback.format_exc())
    finally:
        sys.argv = old_argv
    return _redact(buf.getvalue())


def stop() -> None:
    """Вызывается из другого потока: просит asyncio-цикл бота завершиться."""
    _stop.set()
    loop, task = _state["loop"], _state["task"]
    if loop is not None and task is not None and not loop.is_closed():
        loop.call_soon_threadsafe(task.cancel)
