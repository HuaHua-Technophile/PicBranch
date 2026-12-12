"""Host-only regression checks for the optional Android SMB credentials."""
import argparse
import contextlib
import io
import unittest
from unittest.mock import patch

import fixture_device as device


class FixtureDeviceTest(unittest.TestCase):
    args = argparse.Namespace(adb="adb", serial="fixture", display_id=7)
    display = 'Display id 7: DisplayInfo{"scrcpy", displayId 7, type VIRTUAL}'

    def parse(self, *argv):
        with patch("sys.argv", ["fixture", *argv]), contextlib.redirect_stderr(io.StringIO()):
            return device.parse_fixture_args(argparse.ArgumentParser())

    def test_local_mode_never_calls_adb(self):
        with patch.object(device, "subprocess") as adb:
            with device.provision_fixture(self.parse(), 18446, b"sample"):
                pass
            self.assertFalse(adb.mock_calls)

    def test_incomplete_arguments_and_primary_display_rejected(self):
        for options in [[], ["--display-id", "0"], ["--display-id", "-1"]]:
            with self.subTest(options=options), self.assertRaises(SystemExit):
                self.parse("--adb", "adb", "--serial", "fixture", *options)

    def test_unverified_session_cannot_write(self):
        for runner, display in [("other", self.display), (device.RUNNER, ""),
                                (device.RUNNER, self.display.replace("7", "8")),
                                (device.RUNNER, self.display.replace("VIRTUAL", "INTERNAL")),
                                (device.RUNNER, self.display + "\n" + self.display)]:
            with self.subTest(display=display), patch.object(device, "subprocess") as adb:
                adb.check_output.side_effect = [runner, display]
                with self.assertRaises(RuntimeError), device.provision_fixture(self.args, 18447, b"sample"):
                    self.fail("invalid session started")
                adb.run.assert_not_called()

    def test_only_the_verified_test_package_receives_the_token(self):
        for port, name in device.TOKENS.items():
            with self.subTest(port=port), patch.object(device, "subprocess") as adb:
                adb.check_output.side_effect = [device.RUNNER, self.display] * 3
                with device.provision_fixture(self.args, port, b"sample"):
                    pass
                forward, write, cleanup, remove = adb.run.call_args_list
                self.assertIn("--no-rebind", forward.args[0])
                self.assertEqual(write.kwargs["input"], b"sample")
                for operation in (write, cleanup):
                    command = operation.args[0][-1]
                    self.assertTrue(command.startswith("run-as dev.picbranch.audit sh "))
                    self.assertIn("cache/" + name, command)
                    self.assertNotIn("sample", command)
                self.assertIn("sha256sum", cleanup.args[0][-1])
                self.assertEqual(remove.args[0][-2:], ["--remove", f"tcp:{port}"])

    def test_lost_display_prevents_device_file_cleanup(self):
        with patch.object(device, "subprocess") as adb:
            adb.check_output.side_effect = [device.RUNNER, self.display] * 2 + [device.RUNNER, ""]
            with self.assertRaises(RuntimeError), device.provision_fixture(self.args, 18447, b"sample"):
                pass
            forward, write, remove = adb.run.call_args_list
            self.assertEqual(remove.args[0][-2:], ["--remove", "tcp:18447"])
