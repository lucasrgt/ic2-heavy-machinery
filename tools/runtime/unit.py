"""Run real deterministic core tests; a missing or empty suite fails."""
import subprocess
from paths import *
from compile import javac


def unit():
    jars = sorted((ROOT / 'tests/libs').glob('*.jar'))
    sources = sorted((ROOT / 'tests/unit').glob('*Test.java'))
    if len(jars) < 2 or not sources:
        raise RuntimeError('JUnit runtime or unit tests missing')
    output = BUILD / 'unit-tests'
    cp = [BUILD / 'classes', *jars]
    javac(sources, output, cp)
    subprocess.run(['java','-cp',classpath([output,*cp]),'org.junit.runner.JUnitCore',*[p.stem for p in sources]], check=True)


if __name__ == '__main__':
    unit()
