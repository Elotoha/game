"""Render the 64-frame diamond atlas using the in-game sky."""
import subprocess
import tempfile
from pathlib import Path
from PIL import Image

with tempfile.TemporaryDirectory() as tmp:
    exe = Path(tmp) / 'diamond'
    subprocess.run(['g++', '-std=c++17', '-O3', '-fopenmp', 'diamond.cpp', '-o', exe], check=True)
    sky = Image.open('assets/sky.jpg').convert('RGB').resize((1024, 512))
    data = subprocess.check_output([exe], input=sky.tobytes())
    atlas = Image.new('RGBA', (1792, 1792))
    stride = 224 * 224 * 4
    for i in range(64):
        tile = Image.frombytes('RGBA', (224, 224), data[i*stride:(i+1)*stride])
        assert tile.getchannel("A").getbbox(), f"Empty frame {i}"
        atlas.paste(tile, (i%8*224, i//8*224))
    atlas.save('assets/rock3.webp', quality=96, method=6)
