"""Choose the next version within the configured prerelease or patch series."""
import re
import subprocess
from pathlib import Path


def next_version(base, tags):
    match = re.fullmatch(r'(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-([a-zA-Z][a-zA-Z0-9-]*))?', base)
    if not match:
        raise ValueError('Expected MAJOR.MINOR.PATCH with an optional channel such as -alpha')
    major, minor, patch, channel = match.groups()
    prefix = base + '.' if channel else f'{major}.{minor}.'
    floor = 1 if channel else int(patch)
    numbers = [int(t[len(prefix) + 1:]) for t in tags
               if t.startswith('v' + prefix) and t[len(prefix) + 1:].isascii()
               and t[len(prefix) + 1:].isdigit()]
    return prefix + str(max(floor, max(numbers, default=-1) + 1))


if __name__ == '__main__':
    props = Path(__file__).resolve().parents[1] / 'gradle.properties'
    base, = re.findall(r'^mod_version=(\S+)$', props.read_text(), re.M)
    tags = subprocess.check_output(['git', 'tag', '--list', 'v*'], text=True).splitlines()
    print(next_version(base, tags))
