"""Create local-only credentials for the Set B Kubernetes deployment."""
import os
from pathlib import Path
from secrets import token_hex

path = Path(__file__).resolve().parents[1] / "k8s" / "credentials.env"
try:
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
except FileExistsError:
    print("Using existing k8s/credentials.env")
else:
    with os.fdopen(fd, "w", encoding="utf-8") as output:
        output.write(f"MYSQL_USER=food\nMYSQL_PASSWORD={token_hex(24)}\n"
                     f"MYSQL_ROOT_PASSWORD={token_hex(24)}\nGRAFANA_ADMIN_PASSWORD={token_hex(24)}\n")
    print("Created k8s/credentials.env")
