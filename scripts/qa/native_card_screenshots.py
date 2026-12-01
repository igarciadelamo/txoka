"""Run the ephemeral native screenshot test and retain diagnostics on failure."""

import hashlib
import io
import json
import os
from pathlib import Path, PurePosixPath
import re
import sqlite3
import tempfile
import subprocess
import tarfile
import threading
import time


PACKAGE = "es.igarciadelamo.txoka"
TEST_CLASS = PACKAGE + ".review.NativeReviewScreenshotsTest"
RENDER_TEST_CLASS = PACKAGE + ".ui.components.artwork.CardMosaicRenderingTest"
MATERIAL_TEST_CLASS = PACKAGE + ".ui.components.CardMaterialRenderingTest"
SVG_MATERIAL_TEST_CLASS = PACKAGE + ".ui.components.NativeSvgMaterialIntegrationTest"
EXPECTED_TESTS = 31
FEEDBACK_TEST_CLASSES = [PACKAGE + ".ui.components.CardReflectionTest",
                         PACKAGE + ".ui.components.PersonalCardPresentationTest",
                         PACKAGE + ".ui.received.LibraryCategoryPagerTest",
                         PACKAGE + ".ui.qr.PersonalQrPngTest"]
ROOM_TEST_CLASSES = [PACKAGE + ".data.received.ReceivedContactDaoTest",
                     PACKAGE + ".data.received.TxokaMigrationTest"]
OUTPUT = Path("screenshot-review")
MAX_ARCHIVE = 60 * 1024 * 1024
MAIN_SCENES = {
    "01-personal-leisure.png",
    "02-personal-card-menu.png",
    "03-personal-work.png",
    "04-editor-backgrounds.png",
    "05-editor-spatial-colours-dark.png",
    "06-editor-mosaic-material-dark.png",
    "07-personal-qr.png",
    "08-personal-landscape.png",
    "09-viewer-landscape.png",
    "10-library-coverflow-work.png",
    "11-library-coverflow-friends.png",
    "12-library-category-filter.png",
    "13-library-coverflow-landscape.png",
    "14-received-viewer-landscape.png",
    "15-received-viewer-portrait.png",
    "16-library-shelves.png",
    "17-library-organizer.png",
    "18-library-list.png",
}


def run(*arguments, data=None, timeout=30, check=True):
    result = subprocess.run(arguments, input=data, capture_output=True, timeout=timeout, check=False)
    if check and result.returncode:
        raise RuntimeError(f"Command failed: {arguments[:3]}: {result.stderr.decode(errors='replace')}")
    return result


def adb(*arguments, **kwargs):
    return run("adb", *arguments, **kwargs)


def varint(value):
    result = bytearray()
    while value > 127:
        result.append((value & 127) | 128)
        value >>= 7
    result.append(value)
    return bytes(result)


def field(number, value):
    value = value.encode() if isinstance(value, str) else value
    return varint(number << 3 | 2) + varint(len(value)) + value


def seed_before_instrumentation():
    values = {
        "profile.name": "Marta Ruiz", "profile.phone": "+34600111222",
        "profile.email": "marta@example.com", "profile.linkedin": "", "profile.instagram": "",
        "profile.card.accent": "#6554C0", "profile.card.accent2": "#36C6A8",
        "profile.card.appearance": "1:cWgBoA",
        "workProfile.name": "Marta Ruiz Studio", "workProfile.phone": "+34600111333",
        "workProfile.email": "marta.work@example.com", "workProfile.linkedin": "marta-ruiz",
        "workProfile.instagram": "", "workProfile.card.accent": "#355C7D",
        "workProfile.card.accent2": "#BCB7B0",
        "workProfile.card.appearance": appearance(4, name_finish=4, data_finish=0),
    }
    # The Application starts its DataStore observer before test methods run.
    # Seed while the process is stopped, using the verified PreferencesProto wire fields.
    encoded = b"".join(field(1, field(1, key) + field(2, field(5, value)))
                       for key, value in values.items())
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "run-as", PACKAGE, "mkdir", "-p", "files/datastore")
    adb("shell", "-T", "run-as", PACKAGE, "sh", "-c",
        "'cat > files/datastore/profile.preferences_pb'", data=encoded)

    seed_library_before_instrumentation()
    fixture_path = OUTPUT / "fictional-fixture.json"
    fixture = json.loads(fixture_path.read_text())
    fixture["personal_card_preferences"] = values
    fixture["initial_personal_slot"] = "leisure"
    fixture_path.write_text(json.dumps(fixture, indent=2) + "\n")


def appearance(background, mosaic=0, name_finish=0, data_finish=5, effect=0):
    import base64
    payload = bytes([background | (min(mosaic, 7) << 4),
                     name_finish | (data_finish << 3) | (1 << 6), 1 | (effect << 2)])
    if mosaic >= 7:
        payload += bytes([mosaic])
    return "1:" + base64.urlsafe_b64encode(payload).decode().rstrip("=")


def seed_library_before_instrumentation():
    # Use Room's committed SQL and identity hash instead of a hand-written approximation.
    schema_path = Path("app/schemas/es.igarciadelamo.txoka.data.received.TxokaDatabase/3.json")
    schema = json.loads(schema_path.read_text())["database"]
    if schema["version"] != 3:
        raise RuntimeError("Update the QA fixture for the actual Room schema")
    fixtures = [
        (1, "Iker Navarro", "iker@example.com", "#E15D68", "#11A6AC", appearance(2)),
        (2, "Alba Serrano", "alba@example.com", "#A15F25", "#596465", appearance(4, name_finish=4)),
        (3, "Nerea Vidal", "nerea@example.com", "#E15D68", "#11A6AC", appearance(3)),
        (4, "Leo Marquez", "leo@example.com", "#6554C0", "#36C6A8", appearance(1, mosaic=160)),
        (5, "Hugo Cano", "hugo@example.com", "#E15D68", "#11A6AC", appearance(0, mosaic=5)),
        (6, "Ane Martin", "ane@example.com", "#753C65", "#D88776", appearance(1, mosaic=4)),
        (7, "Clara Soto", "clara@example.com", "#316B9A", "#58B497", None),
    ]
    with tempfile.TemporaryDirectory(prefix="txoka-review-fixture-") as directory:
        path = Path(directory) / "txoka.db"
        with sqlite3.connect(path) as database:
            database.execute("PRAGMA journal_mode=DELETE")
            for entity in schema["entities"]:
                database.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
                for index in entity.get("indices", []):
                    database.execute(index["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
            for query in schema["setupQueries"]:
                database.execute(query)
            database.execute("PRAGMA user_version=" + str(schema["version"]))
            for identity, name, email, accent, accent2, style in fixtures:
                database.execute(
                    "INSERT INTO received_contacts "
                    "(id,name,phone,email,linkedin,instagram,phoneKey,emailKey,note,receivedAt,accentHex,accent2Hex,appearance) "
                    "VALUES (?,?,NULL,?,NULL,NULL,'',?,'',?,?,?,?)",
                    (identity, name, email, email.lower(), 1795219200000 - identity * 3600000,
                     accent, accent2, style))
            database.commit()
            if database.execute("PRAGMA integrity_check").fetchone()[0] != "ok":
                raise RuntimeError("The native review fixture failed its SQLite integrity check")
        adb("shell", "run-as", PACKAGE, "mkdir", "-p", "databases")
        adb("shell", "run-as", PACKAGE, "rm", "-f", "databases/txoka.db-shm", "databases/txoka.db-wal", "databases/txoka.db-journal")
        adb("shell", "-T", "run-as", PACKAGE, "sh", "-c", "'cat > databases/txoka.db'", data=path.read_bytes())
    organization = {
        "version": 1,
        "categories": [
            {"id": "work", "name": "Work", "icon": "WORK", "accent": "#334D68", "accent2": None},
            {"id": "friends", "name": "Friends", "icon": "FRIENDS", "accent": "#723F66", "accent2": None},
            {"id": "travel", "name": "Travel", "icon": "TRAVEL", "accent": "#467361", "accent2": "#BB9D54"},
        ],
        "assignments": {"1": "work", "2": "work", "3": "friends", "4": "friends", "5": "travel", "6": "travel"},
        "cardOrder": {"work": [1, 2], "friends": [3, 4], "travel": [5, 6], "": [7]},
        "favorites": [1, 4], "viewMode": "COVER_FLOW",
    }
    encoded = field(1, field(1, "library.organization") + field(2, field(5, json.dumps(organization, separators=(",", ":")))))
    adb("shell", "-T", "run-as", PACKAGE, "sh", "-c",
        "'cat > files/datastore/library_organization.preferences_pb'", data=encoded)
    (OUTPUT / "fictional-fixture.json").write_text(json.dumps({
        "contacts": [{"id": identity, "name": name, "email": email, "accent": accent,
                      "accent2": accent2, "appearance": style}
                     for identity, name, email, accent, accent2, style in fixtures],
        "room_version": schema["version"], "room_identity_hash": schema["identityHash"],
        "organization": organization,
        "production_seed_changes": False,
    }, indent=2) + "\n")


def host_snapshot(label):
    sections = []
    for command in [
        ["free", "-m"], ["ps", "-eo", "pid,rss,comm", "--sort=-rss"],
        ["adb", "devices", "-l"],
    ]:
        try:
            result = run(*command, timeout=10, check=False)
            text = (result.stdout + result.stderr).decode(errors="replace")
            sections.append("$ " + " ".join(command) + "\n" + "\n".join(text.splitlines()[:35]))
        except (OSError, subprocess.TimeoutExpired) as error:
            sections.append(type(error).__name__)
    (OUTPUT / (label + ".txt")).write_text("\n\n".join(sections) + "\n")


def watch_memory(stop):
    started = time.monotonic()
    with (OUTPUT / "host-memory-samples.log").open("w") as output:
        while not stop.is_set():
            try:
                memory = Path("/proc/meminfo").read_text()
                selected = "\n".join(line for line in memory.splitlines()
                                     if line.startswith(("MemTotal:", "MemAvailable:", "SwapFree:")))
                processes = run("ps", "-eo", "pid,rss,comm", "--sort=-rss", timeout=5, check=False)
                output.write(f"elapsed={time.monotonic()-started:.1f}s\n{selected}\n")
                output.write("\n".join(processes.stdout.decode(errors="replace").splitlines()[:12]) + "\n\n")
                output.flush()
            except (OSError, subprocess.TimeoutExpired):
                pass
            stop.wait(10)


def pull_results(verbose=True, timeout=45):
    result = adb("exec-out", "run-as", PACKAGE, "tar", "-cf", "-", "-C",
                 "files/review-screenshots", ".", timeout=timeout, check=False)
    if result.returncode:
        raise RuntimeError("Could not retrieve native test files: " + result.stderr.decode(errors="replace"))
    if len(result.stdout) > MAX_ARCHIVE:
        raise RuntimeError("Native capture archive exceeds the expected size")
    seen = set()
    expanded = 0
    with tarfile.open(fileobj=io.BytesIO(result.stdout), mode="r:") as archive:
        for entry in archive:
            if entry.isdir() and entry.name in {".", "./"}:
                continue
            name = PurePosixPath(entry.name)
            if (not entry.isfile() or name.is_absolute() or ".." in name.parts
                    or len(name.parts) != 1 or name.name in seen
                    or not re.fullmatch(r"[A-Za-z0-9._-]+\.(?:png|json|xml|txt)", name.name)
                    or entry.size > 10 * 1024 * 1024):
                raise RuntimeError("Unexpected native capture archive entry")
            seen.add(name.name)
            expanded += entry.size
            if expanded > MAX_ARCHIVE or len(seen) > 100:
                raise RuntimeError("Native capture archive exceeds extraction limits")
            data = archive.extractfile(entry).read()
            if len(data) != entry.size:
                raise RuntimeError("Native capture entry is truncated")
            (OUTPUT / name.name).write_bytes(data)
    if verbose:
        print("Retrieved native test files: " + ", ".join(sorted(seen)), flush=True)


def retain_in_progress(stop):
    while not stop.wait(4):
        try:
            pull_results(verbose=False, timeout=10)
        except (OSError, RuntimeError, subprocess.TimeoutExpired, tarfile.TarError):
            pass


def retain_emulator_crash_metadata():
    # Whitelist report fields: never export core dumps, process environment or credentials.
    script = r'''
from pathlib import Path
allowed = {"ProblemType", "Date", "ExecutablePath", "Signal", "SignalName",
           "StacktraceTop", "Stacktrace", "ThreadStacktrace", "AssertionMessage"}
budget = 24000
for report in sorted(Path("/var/crash").glob("*qemu*.crash"))[:4]:
    print("Report:", report.name)
    selected = False
    with report.open(errors="replace") as source:
        for line in source:
            if not line.startswith(" "):
                selected = line.split(":", 1)[0] in allowed
            if selected and budget > 0:
                text = line[:min(budget, 2000)]
                print(text, end="")
                budget -= len(text)
print("Emulator crash database files (metadata only):")
for directory in Path("/tmp").glob("android-*"):
    for entry in sorted(directory.glob("emu-crash*/**/*"))[:40]:
        if entry.is_file():
            print(str(entry), entry.stat().st_size)
'''
    try:
        result = run("sudo", "-n", "python3", "-c", script, timeout=15, check=False)
        (OUTPUT / "emulator-crash-metadata.txt").write_bytes(result.stdout + result.stderr)
    except (OSError, subprocess.TimeoutExpired) as error:
        (OUTPUT / "emulator-crash-metadata.txt").write_text(type(error).__name__ + "\n")


def validate_results():
    manifest = json.loads((OUTPUT / "capture-manifest.json").read_text())
    if manifest.get("failure"):
        raise RuntimeError("Native capture test failed: " + manifest["failure"])
    scenes = {scene["file"]: scene for scene in manifest.get("scenes", [])}
    if not MAIN_SCENES.issubset(scenes):
        raise RuntimeError("The native test did not capture all required scenes")
    for name in MAIN_SCENES:
        data = (OUTPUT / name).read_bytes()
        if not data.startswith(b"\x89PNG\r\n\x1a\n") or hashlib.sha256(data).hexdigest() != scenes[name]["sha256"]:
            raise RuntimeError("Invalid native screenshot: " + name)
    if manifest.get("app_source_sha") != os.environ.get("APP_SOURCE_SHA"):
        raise RuntimeError("The screenshots do not match the reviewed app source")
    if manifest.get("qa_commit_sha") != os.environ.get("GITHUB_SHA"):
        raise RuntimeError("The screenshots do not match the exact QA commit")
    print(f"Validated {len(MAIN_SCENES)} native UI captures.", flush=True)
    def bounded(value):
        if isinstance(value, str):
            return value[:1200] + (" [truncated; complete value in artifact]" if len(value) > 1200 else "")
        if isinstance(value, dict):
            return {key: bounded(item) for key, item in value.items()}
        if isinstance(value, list):
            return [bounded(item) for item in value]
        return value
    print("Native diagnostics: " + json.dumps(bounded(manifest.get("probes", {}))), flush=True)


def main():
    OUTPUT.mkdir(exist_ok=True)
    host_snapshot("host-before-capture")
    stop = threading.Event()
    monitor = threading.Thread(target=watch_memory, args=(stop,), daemon=True)
    monitor.start()
    logcat = None
    retention_stop = threading.Event()
    retention = None
    log = (OUTPUT / "device-logcat.txt").open("wb")
    failure = None
    try:
        adb("wait-for-device", timeout=60)
        adb("shell", "settings", "put", "global", "device_provisioned", "1")
        adb("shell", "settings", "put", "secure", "user_setup_complete", "1")
        adb("shell", "pm", "disable-user", "--user", "0", "com.google.android.googlesdksetup", check=False)
        for path in ["app/build/outputs/apk/debug/app-debug.apk",
                     "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"]:
            if not Path(path).is_file():
                raise RuntimeError("Missing native test APK: " + path)
            adb("install", "-r", path, timeout=90)
        seed_before_instrumentation()
        adb("logcat", "-c", check=False)
        logcat = subprocess.Popen(["adb", "logcat", "-v", "threadtime"], stdout=log, stderr=subprocess.STDOUT)
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
        adb("shell", "input", "keyevent", "KEYCODE_MENU")
        print("Starting bounded native UiAutomation capture (no waitForIdle).", flush=True)
        retention = threading.Thread(target=retain_in_progress, args=(retention_stop,), daemon=True)
        retention.start()
        command = ["adb", "shell", "am", "instrument", "-w", "-r", "-e", "class",
                   ",".join([TEST_CLASS, RENDER_TEST_CLASS, MATERIAL_TEST_CLASS, SVG_MATERIAL_TEST_CLASS, *ROOM_TEST_CLASSES, *FEEDBACK_TEST_CLASSES]),
                   "-e", "qaSha", os.environ.get("GITHUB_SHA", "unspecified"),
                   "-e", "workflowRun", os.environ.get("GITHUB_RUN_ID", "unspecified"),
                   PACKAGE + ".test/androidx.test.runner.AndroidJUnitRunner"]
        with (OUTPUT / "instrumentation.log").open("wb") as report:
            process = subprocess.Popen(command, stdout=report, stderr=subprocess.STDOUT)
            try:
                code = process.wait(timeout=900)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=10)
                raise RuntimeError("Native capture exceeded its 15-minute limit")
        text = (OUTPUT / "instrumentation.log").read_text(errors="replace")
        print(text[-12000:], flush=True)
        if code or "FAILURES!!!" in text or "INSTRUMENTATION_FAILED" in text or f"OK ({EXPECTED_TESTS} tests)" not in text:
            raise RuntimeError("The native screenshot instrumentation did not pass")
    except Exception as error:
        failure = error
    finally:
        retention_stop.set()
        if retention is not None:
            retention.join(timeout=12)
        try:
            pull_results()
        except Exception as error:
            (OUTPUT / "retrieval-error.txt").write_text(str(error) + "\n")
            if failure is None:
                failure = error
        if logcat is not None:
            logcat.terminate()
            try:
                logcat.wait(timeout=10)
            except subprocess.TimeoutExpired:
                logcat.kill()
                logcat.wait(timeout=10)
        log.close()
        stop.set()
        monitor.join(timeout=12)
        host_snapshot("host-after-capture")
        retain_emulator_crash_metadata()
        try:
            result = run("sudo", "-n", "dmesg", "-T", timeout=15, check=False)
            (OUTPUT / "host-dmesg.txt").write_bytes(result.stdout + result.stderr)
        except (OSError, subprocess.TimeoutExpired) as error:
            (OUTPUT / "host-dmesg.txt").write_text(type(error).__name__ + "\n")
    if failure is not None:
        raise failure
    validate_results()


if __name__ == "__main__":
    main()
