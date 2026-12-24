#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
"""TC-UP-15: what the real ingress API of TTN Mapper answers to our uploads, in containers on this computer only.

    python3 tools/ingress-conformance/conformance.py [--plan | --all]

Needs Docker, git and the internet: it fetches the source of the server (MIT licence) from GitHub, and the first time
the images of Go and RabbitMQ. It sends nothing to ttnmapper.org (document 09, obligation 7). It removes its containers
and what it built; the two images stay. --plan prints the cases and starts nothing, --all prints every answer.

The expected answers are those of document 09 §6 to §8, written down here once more on purpose. The limit values are
also those of IngressCheckTest in lib/format-ingress-v4, so the app and the server are asked the same questions.
"""

import base64
import copy
import json
import pathlib
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request

SOURCE = "https://github.com/ttnmapper/ingress-api"
COMMIT = "4e93ff62a079679b428bfd3669fc21c8560e3360"  # document 09 §11 says why this one
BROKER_IMAGE = "rabbitmq:4.2.9-management-alpine"
NAME = "ingress-conformance"  # of the network, the image and, with an ending, the containers
BROKER_LOGIN = b"guest:guest"  # the image's own; the broker is reachable from this computer only

HERE = pathlib.Path(__file__).resolve().parent
GOLDEN = HERE.parent.parent / "lib" / "testing" / "golden"

ACCEPTED = "New packet accepted into queue"
NO_JSON = "Can not parse json body"
RULES = {
    1: "less than 4 satellites",
    2: "accuracy too low",
    3: "hdop is too high",
    4: "latitude not set",
    5: "latitude out of range",
    6: "longitude not set",
    7: "longitude out of range",
    8: "not accepting coordinates on null island",
    9: "Dragino LGT-92 fallback location",
    10: "lat=lon very unlikely. Normally Dragino LGT-92",
    11: "invalid point in south atlantic",
}
ABSENT = None

# Member, value, number of the rule that refuses it (None: accepted)
ONE_MEMBER = [
    *(("satellites", value, rule) for value, rule in [(ABSENT, None), (0, None), (1, 1), (3, 1), (4, None)]),
    *(
        ("accuracy_meters", value, rule)
        for value, rule in [(ABSENT, None), (0, None), (15, None), (15.000001, 2), (15.01, 2), (400, 2)]
    ),
    *(("hdop", value, rule) for value, rule in [(ABSENT, None), (0, None), (5, None), (5.01, 3)]),
    *(
        ("latitude", value, rule)
        for value, rule in [(ABSENT, 4), (0, 4), (89, 5), (-89, 5), (88.9999, None), (-88.9999, None)]
    ),
    *(
        ("longitude", value, rule)
        for value, rule in [(ABSENT, 6), (0, 6), (180, 7), (-180, 7), (179.9999, None), (-179.9999, None)]
    ),
]
# Latitude, longitude, rule
PLACES = [
    (ABSENT, ABSENT, 4),
    (0.5, 0.6, 8),
    (0.9, -0.9, 8),
    (-0.9, 0.5, 8),
    (1, 0.5, None),
    (0.5, -1, None),
    (24.35, 24.35, 9),
    (24.36, 24.36, 10),
    (40, 40, 10),
    (-39.096433, -27.514306, 11),
    (-39.096433, -27.514307, None),
]
NOWHERE = {"latitude": 0, "longitude": 0}
# The first rule that is broken gives the message
SEVERAL = [
    ({**NOWHERE, "satellites": 2, "accuracy_meters": 30, "hdop": 9}, 1),
    ({**NOWHERE, "accuracy_meters": 30, "hdop": 9}, 2),
    ({**NOWHERE, "hdop": 9}, 3),
    (NOWHERE, 4),
]


def cases():
    """Group, name, body, expected message, and the changes that document 09 §7 describes."""
    for folder in ("golden-ingress", "golden-ingress-chirpstack"):
        for file in sorted((GOLDEN / folder).glob("*.json")):
            yield "golden payloads", f"{folder}/{file.name}", file.read_bytes(), ACCEPTED, {}

    base = json.loads((GOLDEN / "golden-ingress" / "tts-one-gateway.json").read_text(encoding="utf-8"))

    def case(group, change, message, cleaned=None):
        payload = {name: value for name, value in {**base, **change}.items() if value is not ABSENT}
        name = ", ".join(f"{member} {'absent' if value is ABSENT else value}" for member, value in change.items())
        return group, name, json.dumps(payload).encode(), message, cleaned or {}

    changes = [({member: value}, rule) for member, value, rule in ONE_MEMBER]
    changes += [({"latitude": lat, "longitude": lon}, rule) for lat, lon, rule in PLACES]
    changes += SEVERAL
    for change, rule in changes:
        yield case("rules", change, RULES.get(rule, ACCEPTED))
    for change, rule in changes:
        if rule:
            yield case("rules, as an experiment", {**change, "experiment": "tc-up-15"}, ACCEPTED)
    yield case("rules", {"satellites": 2, "experiment": ""}, RULES[1])

    gateway = base["gateways"][0]
    for member, value, message in [
        ("altitude", 30.5, NO_JSON),
        ("altitude", 30, ACCEPTED),
        ("fine_timestamp_encrypted", "%%%", NO_JSON),
        ("fine_timestamp_encrypted", "AQIDBA==", ACCEPTED),
    ]:
        group, _, body, *rest = case("types", {"gateways": [{**gateway, member: value}]}, message)
        yield group, f"gateway {member} {value}", body, *rest

    yield case("clean-up", {"altitude": 65500}, ACCEPTED, {"altitude": -36})
    yield case("clean-up", {"altitude": 65500, "experiment": "tc-up-15"}, ACCEPTED)
    yield case("clean-up", {"frequency": 868099976}, ACCEPTED, {"frequency": 868100000})
    yield case("clean-up", {"frequency": 868}, ACCEPTED, {"frequency": 868000000})


def differences(sent, queued, path=""):
    """What the server changed, apart from the two things it always does (document 09 §7.3)."""
    if isinstance(sent, dict) and isinstance(queued, dict):
        for name in sorted(sent.keys() | queued.keys()):
            here = f"{path}.{name}" if path else name
            if name not in queued:
                if sent[name] not in (0, ""):
                    yield f"{here}: {sent[name]} is missing"
            elif name not in sent:
                if not (name == "attributes" and queued[name] is None):
                    yield f"{here}: {queued[name]} was not sent"
            else:
                yield from differences(sent[name], queued[name], here)
    elif isinstance(sent, list) and isinstance(queued, list) and len(sent) == len(queued):
        for index, (one, other) in enumerate(zip(sent, queued)):
            yield from differences(one, other, f"{path}[{index}]")
    elif sent != queued:
        yield f"{path}: {sent} became {queued}"


def docker(*arguments, check=True):
    result = subprocess.run(["docker", *arguments], capture_output=True, text=True, encoding="utf-8", errors="replace")
    if check and result.returncode:
        sys.exit(f"docker {arguments[0]}: {result.stderr.strip()[-2000:]}")
    return result.stdout.strip()


def address(container, port):
    """Docker chose a free port of 127.0.0.1."""
    return "http://" + docker("port", container, str(port)).splitlines()[0]


def request(url, body=None, method=None, login=None):
    if not url.startswith("http://127.0.0.1:"):
        raise ValueError(url)
    asked = urllib.request.Request(url, body, {"Content-Type": "application/json"}, method=method)
    if login:
        asked.add_header("Authorization", "Basic " + base64.b64encode(login).decode())
    try:
        with urllib.request.urlopen(asked, timeout=10) as answer:
            return answer.status, answer.read().decode()
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode()


def wait_for(what, ready, seconds=60):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        try:
            if ready():
                return
        except OSError:
            pass
        time.sleep(0.5)
    sys.exit(f"{what} does not start:\n{docker('logs', '--tail', '20', what, check=False)}")


class Broker:
    """The RabbitMQ behind the server, through its management API."""

    def __init__(self, url):
        self.url = url

    def ask(self, path, body=None, method=None):
        body = None if body is None else json.dumps(body).encode()
        return request(f"{self.url}/api/{path}", body, method, BROKER_LOGIN)

    def listen(self):
        for path, body, method in [
            ("exchanges/%2F/new_packets", {"type": "fanout", "durable": True}, "PUT"),
            ("queues/%2F/conformance", {"durable": True}, "PUT"),
            ("bindings/%2F/e/new_packets/q/conformance", {}, "POST"),
        ]:
            status, answer = self.ask(path, body, method)
            if status not in (201, 204):
                sys.exit(f"RabbitMQ: {path}: {status} {answer}")

    def take(self, seconds):
        """All messages, as soon as there is one."""
        end = time.monotonic() + seconds
        question = {"count": 50, "ackmode": "ack_requeue_false", "encoding": "auto"}
        while True:
            _, answer = self.ask("queues/%2F/conformance/get", question, "POST")
            messages = [json.loads(message["payload"]) for message in json.loads(answer)]
            if messages or time.monotonic() > end:
                return messages
            time.sleep(0.05)


def start(folder):
    """The server and its broker; returns their addresses."""
    source = str(pathlib.Path(folder) / "ingress-api")
    subprocess.run(["git", "clone", "-q", "--no-checkout", SOURCE, source], check=True)
    subprocess.run(["git", "-C", source, "-c", "core.autocrlf=false", "checkout", "-q", COMMIT], check=True)
    (pathlib.Path(source) / "ingress-api").unlink()  # a program that lies in the repository; we build our own
    docker("network", "create", NAME)
    local = ("run", "-d", "--network", NAME)
    docker(*local, "--name", f"{NAME}-broker", "-p", "127.0.0.1::15672", BROKER_IMAGE)
    docker("build", "-q", "-t", NAME, "-f", str(HERE / "Dockerfile"), source)
    broker = address(f"{NAME}-broker", 15672)
    wait_for(f"{NAME}-broker", lambda: request(f"{broker}/api/overview", login=BROKER_LOGIN)[0] == 200)
    # The server ends when it finds no broker, and that listens for programs last
    wait_for(
        f"{NAME}-broker",
        lambda: "5672" in docker("exec", f"{NAME}-broker", "rabbitmq-diagnostics", "-q", "listeners", check=False),
    )
    docker(*local, "--name", f"{NAME}-server", "-e", f"AMQP_HOST={NAME}-broker", "-p", "127.0.0.1::8080", NAME)
    server = address(f"{NAME}-server", 8080)
    wait_for(f"{NAME}-server", lambda: request(f"{server}/metrics")[0] == 200)
    return server, Broker(broker)


def remove():
    for name in (f"{NAME}-server", f"{NAME}-broker"):
        docker("rm", "-f", "-v", name, check=False)
    docker("network", "rm", NAME, check=False)
    docker("rmi", NAME, check=False)


def judge(server, broker, body, message, cleaned):
    """What is not as document 09 says; empty when all is well."""
    status, answer = request(f"{server}/android/v4", body, "POST")
    expected = {"success": message == ACCEPTED, "message": message}
    if status != 200 or json.loads(answer) != expected:
        yield f"expected {expected}, got {status} {answer.strip()}"
    messages = broker.take(3 if message == ACCEPTED else 0.15)
    if len(messages) != (message == ACCEPTED):
        yield f"{len(messages)} messages in the queue"
    for queued in messages[:1]:
        yield from differences({**copy.deepcopy(json.loads(body)), **cleaned}, queued)


def main():
    listed = list(cases())
    if "--plan" in sys.argv:
        for group, name, _, message, _ in listed:
            print(f"{group}: {name}: {message}")
        return 0
    if docker("ps", "-aq", "--filter", f"name=^{NAME}-"):
        sys.exit(f"There are containers named {NAME}-…: another run, or one that was broken off. Remove them first.")
    results = {}
    with tempfile.TemporaryDirectory(prefix=NAME, ignore_cleanup_errors=True) as folder:
        try:
            server, broker = start(folder)
            broker.listen()
            for group, name, body, message, cleaned in listed:
                wrong = list(judge(server, broker, body, message, cleaned))
                results.setdefault(group, []).append(not wrong)
                if wrong or "--all" in sys.argv:
                    print(f"{group}: {name}: {'; '.join(wrong) or message}")
        finally:
            remove()
    for group, good in results.items():
        print(f"{group}: {sum(good)} of {len(good)} as expected")
    return 0 if all(all(good) for good in results.values()) else 1


if __name__ == "__main__":
    sys.exit(main())
