# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
"""Makes src/main/res/raw/packet.wav, the sound for a packet: a short high tone that dies away (TDS-9.1)."""
import math
import pathlib
import struct
import wave

RATE = 44100
SECONDS = 0.16
PARTS = ((1568, 0.6), (3136, 0.15))  # In Hz, and how loud


def sample(n: int) -> int:
    t = n / RATE
    tone = sum(loud * math.sin(2 * math.pi * hertz * t) for hertz, loud in PARTS)
    # Both ends at zero, or the speaker clicks
    shape = min(1, t / 0.004) * math.exp(-t / 0.035) * min(1, (SECONDS - t) / 0.01)
    return round(32767 * tone * shape)


target = pathlib.Path(__file__).parent / "src/main/res/raw/packet.wav"
target.parent.mkdir(exist_ok=True)
with wave.open(str(target), "wb") as out:
    out.setnchannels(1)
    out.setsampwidth(2)
    out.setframerate(RATE)
    out.writeframes(b"".join(struct.pack("<h", sample(n)) for n in range(round(RATE * SECONDS))))
