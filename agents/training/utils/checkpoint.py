import re
from pathlib import Path
import torch
import torch.nn as nn
import torch.optim as optim


CHECKPOINT_DIR = Path(__file__).resolve().parents[1] / "checkpoints"


def find_latest_checkpoint(prefix: str) -> int | None:
    pattern = re.compile(f"{re.escape(prefix)}_(\\d+)\\.pt$")
    latest: int | None = None
    for path in CHECKPOINT_DIR.glob(f"{prefix}_*.pt"):
        match = pattern.match(path.name)
        if not match:
            continue
        episode = int(match.group(1))
        if latest is None or episode > latest:
            latest = episode
    return latest


def load_latest_checkpoint(model: nn.Module, optimizer: optim.Optimizer, prefix: str) -> int:
    latest = find_latest_checkpoint(prefix)

    # no checkpoint found, start from scratch
    if latest is None:
        return 1

    return load_checkpoint(model, optimizer, latest, prefix)


def save_checkpoint(model: nn.Module, optimizer: optim.Optimizer, episode: int, prefix: str):
    CHECKPOINT_DIR.mkdir(parents=True, exist_ok=True)
    path = CHECKPOINT_DIR / f"{prefix}_{episode:07d}.pt"
    torch.save(
        {
            "model_state_dict": model.state_dict(),
            "optimizer_state_dict": optimizer.state_dict(),
        },
        path,
    )

def load_checkpoint(model: nn.Module, optimizer: optim.Optimizer, episode: int, prefix: str) -> int:
    path = CHECKPOINT_DIR / f"{prefix}_{episode:07d}.pt"

    checkpoint = torch.load(path, map_location="cpu")
    model.load_state_dict(checkpoint["model_state_dict"])
    optimizer.load_state_dict(checkpoint["optimizer_state_dict"])

    return episode + 1
