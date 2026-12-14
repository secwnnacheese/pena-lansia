"""Skematik wiring PENA gaya SparkFun, kompak: modul di kiri, sub-rangkaian
indikator disusun grid di kanan, sambungan GPIO memakai label net.
Sumber kebenaran: pena-net.json (netlist yang sama dipakai renderer blok).
"""
from pathlib import Path
import schemdraw
from schemdraw import elements as elm
from schemdraw.elements import Ic, IcPin as Pin

schemdraw.use("svg")
OUT = Path(__file__).with_name("pena-schematic")

with schemdraw.Drawing(show=False) as d:
    d.config(fontsize=12, unit=1.0, lw=1.1)

    esp = d.add(Ic(
        pins=[Pin(name=n, side="right", slot=f"{i+1}/9") for i, n in enumerate(
            ["VIN", "GND", "3V3", "GPIO21", "GPIO22", "GPIO14", "GPIO26", "GPIO27", "GPIO25"])],
        size=(3.6, 7.6), leadlen=1.2, label=""))

    d.add(elm.Label().at((esp.center[0], esp.center[1] + 4.4)).label("U1 ESP32 DevKit V1", fontsize=10.5))

    for pin in ["3V3", "GPIO21", "GPIO22", "GPIO14", "GPIO26", "GPIO27", "GPIO25"]:
        d += elm.Line().at(esp.anchors[pin]).right().length(0.9) \
             .label(pin, "top", ofst=0.12, fontsize=9.5).dot(open=True)

    d += elm.Line().at(esp.anchors["VIN"]).right().length(0.7)
    d += elm.Vdd().label("+5 V", "left", fontsize=9.5, ofst=0.4)
    d += elm.Line().at(esp.anchors["GND"]).right().length(0.5)
    d += elm.Ground()

    mpu = d.add(Ic(
        pins=[Pin(name=n, side="left", slot=f"{i+1}/4") for i, n in enumerate(["VCC", "SDA", "SCL", "GND"])],
        size=(2.6, 4.2), leadlen=1.2, label="U2 MPU-6050").at((8.3, 5.6)))
    for pin, net in [("VCC", "3V3"), ("SDA", "SDA"), ("SCL", "SCL")]:
        d += elm.Line().at(mpu.anchors[pin]).left().length(1.0).label(net, "top", ofst=0.12, fontsize=9.5)
    d += elm.Line().at(mpu.anchors["GND"]).left().length(0.8)
    d += elm.Ground()

    def branch(x, y, gpio, elem, name):
        d.add(elm.Label().at((x, y + 1.5)).label(gpio, fontsize=9.5))
        el = elem.down().at((x, y))
        d.add(el)
        d.add(elm.Label().at((x + 1.25, y - 0.45)).label(name, fontsize=9.5))
        d.add(elm.Ground())

    branch(6.6, 3.0, "GPIO26", elm.Resistor(), "2×1 kΩ")
    d += elm.LED().down().at((6.6, 0.9)).label("D1 hijau", "right", fontsize=9.5)
    d += elm.Ground()

    branch(9.9, 3.0, "GPIO27", elm.Resistor(), "2×1 kΩ")
    d += elm.LED().down().at((9.9, 0.9)).label("D2 merah", "right", fontsize=9.5)
    d += elm.Ground()

    branch(6.6, -4.2, "GPIO14", elm.Button(), "S1 tombol")
    branch(9.9, -4.2, "GPIO25", elm.Speaker(), "BZ1")

    pass

d.save(str(OUT) + ".svg", dpi=220)
print("svg:", OUT.with_suffix(".svg"))
