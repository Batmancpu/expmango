import unittest
from timeline import timeline


class TimingTest(unittest.TestCase):
    def test_irregular(self):
        times = ["8.0", "8.033", "8.067", "8.167"]
        rows = timeline([dict(best_effort_timestamp_time=x) for x in times])
        self.assertEqual([row[1] for row in rows], [0, 33, 67, 167])
        self.assertEqual([row[3] for row in rows], [0, 0, 0, 1])

    def test_invalid(self):
        for stamps in [[], [0], [1, 1], [1, 0], [1, "NaN"], [0, None]]:
            with self.assertRaises(ValueError):
                timeline([dict(best_effort_timestamp_time=v) for v in stamps])


if __name__ == "__main__":
    unittest.main()
