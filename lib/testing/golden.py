#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
"""Writes the golden files in lib/testing/golden: the upload that belongs to each test message.

Written from the design (FDS 3.2, 3.3 and 10.6, document 09) and, for what TTN Mapper v3 sends, from its
ObjectCopy.kt at be325ba; never from the code in lib/, so that a mistake there shows. Needs Python 3.9.
"""
import datetime
import json
import math
import pathlib
import re

HERE = pathlib.Path(__file__).parent
ID = "0b0f6b1e-6f0b-4c55-9d0a-0f5a3a3f1d11"
AGENT = "ThingsMapper/0.1.0 (test)"
FIX = dict(latitude=52.123456, longitude=5.654321, altitude=12.5, accuracy_meters=4.2, satellites=9, hdop=0.9)
ARRIVAL = "2026-12-01T10:00:01.5Z"
HOME = "NS_TTS_V3://"


def nanos(text):
    """RFC 3339 in nanoseconds since 1970; Python itself knows only microseconds."""
    day, fraction, zone = re.fullmatch(r"([^.Z+]+?)(?:\.(\d+))?(Z|[+-]\d\d:\d\d)", text).groups()
    seconds = datetime.datetime.fromisoformat(day + ("+00:00" if zone == "Z" else zone)).timestamp()
    return int(seconds) * 10**9 + int((fraction or "0").ljust(9, "0"))


def stamp(ns):
    day = datetime.datetime.fromtimestamp(ns // 10**9, datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S")
    rest = f"{ns % 10**9:09d}"
    while rest.endswith("000"):  # in steps of milli, micro and nano
        rest = rest[:-3]
    return day + (f".{rest}" if rest else "") + "Z"


def numbers(value):
    """JSON of Protocol Buffers may hold a number as a string; only names and ids are to stay text."""
    names = "f_port f_cnt fPort fCnt frequency rssi snr channel antenna timestamp".split()
    if isinstance(value, list):
        return [numbers(item) for item in value]
    if not isinstance(value, dict):
        return value
    return {key: json.loads(item) if key in names and isinstance(item, str) else numbers(item)
            for key, item in value.items()}


def located(item):
    """Both servers leave out what is 0, so one coordinate alone means that the other is 0 (FDS 3.2)."""
    place = item.get("location", {})
    if "latitude" not in place and "longitude" not in place:
        return {}
    return {"latitude": 0.0, "longitude": 0.0, **place}


def known(members):
    return {name: value for name, value in members.items() if value is not None and value != ""}


def whole(value):
    return None if value is None else math.floor(value + 0.5)


def coding(rate):
    found = re.fullmatch(r"CR_(\d+)_(\d+)", rate or "")
    return f"{found[1]}/{found[2]}" if found else rate


def eui(text):
    return text.upper() if text and re.fullmatch(r"[0-9A-Fa-f]{16}", text) else None


def network(tenant, net):
    return f"{HOME}{tenant or ''}@{net.upper().zfill(6)}" if net else None


def of_tts(message):
    """The measurement in a message of The Things Stack (FDS 3.2.1, 3.3)."""
    ids, up = message["end_device_ids"], message["uplink_message"]
    received = up.get("received_at")
    time = nanos(message.get("received_at") or received)
    nets = up.get("network_ids", {})
    home = network(nets.get("tenant_id"), nets.get("net_id"))
    rate = up["settings"]["data_rate"]
    lora, fsk, hopping = (rate.get(name, {}) for name in ("lora", "fsk", "lrfhss"))
    gateways = []
    for item in up.get("rx_metadata", []):
        own, broker = item["gateway_ids"], item.get("packet_broker")
        gateway = (broker or {}).get("forwarder_gateway_id") or own["gateway_id"]
        if gateway == "packetbroker":
            continue
        net = home
        if broker is not None:
            tenant = broker.get("forwarder_tenant_id")
            net = "thethingsnetwork.org" if tenant == "ttnv2" else network(tenant, broker.get("forwarder_net_id"))
        name = eui((broker or {}).get("forwarder_gateway_eui")) or eui(own.get("eui"))
        place = located(item)
        gateways.append(dict(
            network_id=net, gtw_id=gateway, gtw_eui=name or eui(gateway[4:] if gateway.startswith("eui-") else None),
            antenna_index=item.get("antenna_index", 0), time=nanos(item["time"]) if "time" in item else time,
            timestamp=item.get("timestamp"),
            fine_timestamp=int(item["fine_timestamp"]) if "fine_timestamp" in item else None,
            fine_timestamp_encrypted=item.get("encrypted_fine_timestamp"),
            encrypted_fine_timestamp_key_id=item.get("encrypted_fine_timestamp_key_id"),
            channel=item.get("channel_index"), rssi=item.get("rssi", item.get("channel_rssi")),
            signal_rssi=item.get("signal_rssi"), snr=item.get("snr"), latitude=place.get("latitude"),
            longitude=place.get("longitude"), altitude=whole(place.get("altitude")),
            location_accuracy=whole(place.get("accuracy")), location_source=place.get("source")))
    return dict(
        network_id=home, app_id=ids.get("application_ids", {}).get("application_id"), dev_id=ids["device_id"],
        dev_eui=eui(ids.get("dev_eui")), time=time, port=up.get("f_port"), counter=up.get("f_cnt", 0),
        frequency=int(up["settings"]["frequency"]),
        modulation="LORA" if "lora" in rate else "FSK" if "fsk" in rate else "LR_FHSS",
        bandwidth=lora.get("bandwidth") or hopping.get("operating_channel_width"),
        spreading_factor=lora.get("spreading_factor"), bit_rate=fsk.get("bit_rate"),
        coding_rate=None if "fsk" in rate else coding(
            lora.get("coding_rate") or hopping.get("coding_rate") or up["settings"].get("coding_rate")),
        gateways=gateways), nanos(received) if received else time


def of_chirpstack(event):
    """The measurement in an event of ChirpStack v4 (FDS 3.2.2); the network of the profile is called test."""
    info, tx = event["deviceInfo"], event["txInfo"]
    good = [item for item in event.get("rxInfo", []) if item.get("crcStatus", "CRC_OK") == "CRC_OK"]
    heard = [next((item[name] for name in ("gwTime", "time", "nsTime") if name in item), None) for item in good]
    time = nanos(event.get("time") or next((at for at in heard if at), None) or ARRIVAL)
    lora, fsk, hopping = (tx["modulation"].get(name, {}) for name in ("lora", "fsk", "lrFhss"))
    gateways = []
    for item, at in zip(good, heard):
        place = located(item)
        gateways.append(dict(
            network_id="NS_CHIRP://test", gtw_id="eui-" + item["gatewayId"].lower(), gtw_eui=eui(item["gatewayId"]),
            antenna_index=item.get("antenna", 0), time=nanos(at) if at else time, channel=item.get("channel"),
            rssi=item.get("rssi"), snr=item.get("snr"), latitude=place.get("latitude"),
            longitude=place.get("longitude"), altitude=whole(place.get("altitude")),
            location_accuracy=whole(place.get("accuracy")), location_source=place.get("source")))
    return dict(
        network_id="NS_CHIRP://test", app_id=info.get("applicationName") or info.get("applicationId"),
        dev_id=info.get("deviceName"), dev_eui=eui(info["devEui"]), time=time, port=event.get("fPort"),
        counter=event.get("fCnt"), frequency=tx["frequency"],
        modulation="LORA" if lora else "FSK" if fsk else "LR_FHSS",
        bandwidth=lora.get("bandwidth") or hopping.get("operatingChannelWidth"),
        spreading_factor=lora.get("spreadingFactor"), bit_rate=fsk.get("datarate"),
        coding_rate=coding(lora.get("codeRate") or hopping.get("codeRate")), gateways=gateways)


def ingress(measured):
    """The body of POST /android/v4 (document 09, sections 4 and 5)."""
    gateways = [known(gateway) for gateway in measured["gateways"]]
    return known({**measured, "gateways": gateways, **FIX, "accuracy_source": "gps", "userid": ID, "useragent": AGENT})


def uplink(measured, received):
    """The message of the uplink-message format (FDS-10.6)."""
    heard = []
    for item in measured["gateways"]:
        place = {"latitude": item["latitude"], "longitude": item["longitude"], "altitude": item["altitude"],
                 "source": item["location_source"]}
        heard.append(known({
            "gateway_ids": known({"gateway_id": item["gtw_id"], "eui": item["gtw_eui"]}), "time": stamp(item["time"]),
            "timestamp": item["timestamp"], "rssi": item["rssi"], "channel_rssi": item["rssi"],
            "signal_rssi": item["signal_rssi"], "snr": item["snr"], "channel_index": item["channel"],
            "location": known(place) or None}))
    rate = {"LORA": {"lora": known({key: measured[key] for key in ("bandwidth", "spreading_factor", "coding_rate")})},
            "FSK": {"fsk": known({"bit_rate": measured["bit_rate"]})}}.get(measured["modulation"])
    tenant, net = (measured["network_id"] or f"{HOME}@")[len(HOME):].rsplit("@", 1)
    payload = {key: FIX[key] for key in ("latitude", "longitude", "altitude", "hdop")}
    return {
        "end_device_ids": known({"device_id": measured["dev_id"], "dev_eui": measured["dev_eui"],
                                 "application_ids": {"application_id": measured["app_id"]}}),
        "received_at": stamp(measured["time"]),
        "uplink_message": known({
            "received_at": stamp(received), "f_port": measured["port"], "f_cnt": measured["counter"],
            "settings": known({"frequency": str(measured["frequency"]), "data_rate": rate}), "rx_metadata": heard,
            "network_ids": known({"net_id": net, "tenant_id": tenant}) or None,
            "decoded_payload": {**payload, "sats": FIX["satellites"], "accuracy": FIX["accuracy_meters"]}})}


def ttn_mapper(message):
    """What TTN Mapper v3 sends: whole milliseconds, 0 for what it does not know, no satellites and no HDOP."""
    ids, up = message["end_device_ids"], message["uplink_message"]
    nets, lora = up.get("network_ids", {}), up["settings"]["data_rate"]["lora"]
    # Without network ids, as from servers of early 2021, this really is the text "null"
    home = f"{HOME}{nets.get('tenant_id', 'null')}@{nets.get('net_id', 'null')}"
    gateways = []
    for item in up["rx_metadata"]:
        own, broker, place = item["gateway_ids"], item.get("packet_broker"), item.get("location", {})
        gateway, name, net = own.get("gateway_id"), own.get("eui"), home
        if broker is not None:
            tenant = broker.get("forwarder_tenant_id")
            net = "thethingsnetwork.org" if tenant == "ttnv2" else f"{HOME}{tenant}@{broker['forwarder_net_id']}"
            name = broker.get("forwarder_gateway_eui", name)
            gateway = broker.get("forwarder_gateway_id", gateway)
        if gateway in (None, "packetbroker"):
            continue
        if not name and gateway.startswith("eui-") and len(gateway) == 20:
            name = gateway[4:].upper()
        gateways.append(known(dict(
            network_id=net, gtw_id=gateway, gtw_eui=name, antenna_index=item.get("antenna_index", 0),
            # Without a time it takes the clock of the phone, which no file can hold
            time=nanos(item["time"]) // 10**6 * 10**6 if "time" in item else None, timestamp=item.get("timestamp"),
            channel=item.get("channel_index"), rssi=item.get("rssi"), signal_rssi=item.get("signal_rssi"),
            snr=item.get("snr"), latitude=place.get("latitude", 0.0), longitude=place.get("longitude", 0.0),
            altitude=place.get("altitude", 0), location_accuracy=place.get("accuracy", 0),
            location_source=place.get("source"))))
    return known(dict(
        network_id=home, app_id=ids["application_ids"]["application_id"], dev_id=ids["device_id"],
        dev_eui=ids.get("dev_eui"), time=nanos(message["received_at"]) // 10**6 * 10**6, port=up.get("f_port", 0),
        counter=up.get("f_cnt"), frequency=int(up["settings"]["frequency"]), modulation="LORA",
        bandwidth=lora["bandwidth"], spreading_factor=lora["spreading_factor"],
        coding_rate=up["settings"].get("coding_rate"), gateways=gateways, latitude=FIX["latitude"],
        longitude=FIX["longitude"], altitude=FIX["altitude"], accuracy_meters=FIX["accuracy_meters"],
        accuracy_source="gps", userid=ID, useragent="Android16 App1:1.0"))


def write(folder, name, content):
    target = HERE / "golden" / folder / f"{name}.json"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(content, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def main():
    for path in sorted([*(HERE / "fixtures/tts").glob("*.json"), *(HERE / "upstream-fixtures").glob("tts-*.json")]):
        message = numbers(json.loads(path.read_text(encoding="utf-8")))
        if "uplink_message" not in message or message.get("simulated"):
            continue
        measured, received = of_tts(message)
        write("golden-ingress", path.stem, ingress(measured))
        write("golden-uplink", path.stem, uplink(measured, received))
        if path.parent.name == "upstream-fixtures":
            write("golden-ttnmapper-v3", path.stem, ttn_mapper(message))
    for path in sorted((HERE / "fixtures/chirpstack").glob("*.json")):
        event = numbers(json.loads(path.read_text(encoding="utf-8")))
        if "rxInfo" in event or "fCnt" in event:
            write("golden-ingress-chirpstack", path.stem, ingress(of_chirpstack(event)))


if __name__ == "__main__":
    main()
