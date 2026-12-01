import struct
import unittest

from audit_reference_bundle import ROOT, merge, record_bytes
from decode_game_data import NAMES, decode_blob


class ReferenceBundleTest(unittest.TestCase):
    def test_record_slices_round_trip_every_source_and_project_binary(self):
        for name in NAMES:
            raw = (ROOT / f'Server/resources/ThanhBN/update_data/{name}').read_bytes()
            chunks = record_bytes(name, raw)
            self.assertEqual(raw, struct.pack('>h', len(chunks)) + b''.join(chunks))

    def test_merge_preserves_nonplaceholder_records_and_is_repeatable(self):
        for name, repaired in [('dart', {63, 64, 65, 66}), ('effect', set(range(172, 193)))]:
            reference = (ROOT / f'Server/resources/ThanhBN/update_data/{name}').read_bytes()
            chunks = record_bytes(name, reference)
            if name == 'dart':
                original_chunks = chunks[:64]
                original_chunks[63] = struct.pack('>10h', 63, 1, 1, 50, 0, 0, 0, 0, 0, 0)
                # The captured dart 62 differs in timing; preserve local timing.
                chunks[62] = chunks[62][:2] + struct.pack('>h', 1) + chunks[62][4:]
                reference = struct.pack('>h', len(chunks)) + b''.join(chunks)
            else:
                original_chunks = chunks[:173]
                original_chunks[172] = struct.pack('>hB', 173, 3) + b''.join(
                    struct.pack('>hbb', *frame) for frame in [(20,-1,-25),(16,-3,-16),(34,0,-8)])
            original = struct.pack('>h', len(original_chunks)) + b''.join(original_chunks)
            updated, changes = merge(name, original, reference)
            self.assertEqual(repaired, {c['index'] for c in changes})
            old, new, wanted = (decode_blob(name, value) for value in (original, updated, reference))
            for index, row in enumerate(new):
                self.assertEqual(wanted[index] if index in repaired else old[index], row)
            self.assertEqual(updated, (ROOT / f'Server/resources/ThanhBN/update_data/{name}').read_bytes())
            self.assertEqual((updated, []), merge(name, updated, reference))

    def test_existing_custom_effect_is_not_overwritten(self):
        reference = (ROOT / 'Server/resources/ThanhBN/update_data/effect').read_bytes()
        chunks = record_bytes('effect', reference)
        custom = struct.pack('>hB', 173, 1) + struct.pack('>hbb', 12334, 7, -9)
        chunks[172] = custom
        current = struct.pack('>h', len(chunks)) + b''.join(chunks)
        self.assertEqual((current, []), merge('effect', current, reference))


if __name__ == '__main__':
    unittest.main()
