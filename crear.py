import re, pathlib
t = pathlib.Path("riftwise_completo.txt").read_text(encoding="utf-8")
p = re.split(r"^===== ARCHIVO: (\S+) =====\n", t, flags=re.M)
for nombre, cuerpo in zip(p[1::2], p[2::2]):
    f = pathlib.Path(nombre)
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(cuerpo, encoding="utf-8")
    print("creado", nombre)
