from __future__ import annotations
import json, sys, unittest
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from generate_chatgpt_cloud_pack import ANIMATIONS, generate_pack

class ChatGPTCloudPackTests(unittest.TestCase):
    def test_generated_pack_is_complete_and_transparent(self):
        path = generate_pack()
        try:
            with ZipFile(path) as archive:
                self.assertIsNone(archive.testzip())
                manifest = json.loads(archive.read("manifest.json"))
                self.assertEqual(manifest["character_name"], "chatgpt_cloud")
                self.assertEqual(len(manifest["animations"]), 30)
                self.assertEqual(sum(x["frame_count"] for x in manifest["animations"].values()), 194)
                self.assertEqual(set(manifest["supported_categories"]), set(manifest["animations"]))
                self.assertEqual(manifest["avatar_source"], {"type":"animation","animation":"idle","frame":0})
                widths, heights = [], []
                for name, spec in manifest["animations"].items():
                    with Image.open(BytesIO(archive.read(spec["file"]))) as strip:
                        self.assertEqual(strip.size, (spec["frame_count"]*200, 200), name)
                        alpha = strip.convert("RGBA").getchannel("A")
                        self.assertEqual(alpha.getextrema()[0], 0, name)
                        for index in range(spec["frame_count"]):
                            cell = alpha.crop((index*200,0,(index+1)*200,200))
                            bounds = cell.getbbox()
                            self.assertIsNotNone(bounds, f"{name} frame {index}")
                            widths.append(bounds[2]-bounds[0])
                            heights.append(bounds[3]-bounds[1])
                self.assertLessEqual(max(widths)-min(widths), 25)
                self.assertLessEqual(max(heights)-min(heights), 35)
                walk = Image.open(BytesIO(archive.read("walk.png"))).convert("RGBA")
                self.assertNotEqual(walk.crop((0,0,200,200)).tobytes(), walk.crop((800,0,1000,200)).tobytes())
        finally:
            path.unlink(missing_ok=True)

if __name__ == "__main__":
    unittest.main()
