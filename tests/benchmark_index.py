"""Create the insert-first reference Android project under TEMP. Print its path on success."""

import hashlib
import os
from pathlib import Path
import shutil
import sys
import tempfile


ROOT = Path(__file__).resolve().parents[1]
INDEX = Path("app/src/main/java/dev/picbranch/index/Index.java")
BUILD_INPUTS = (
    "settings.gradle", "build.gradle", "gradle.properties", "gradlew", "gradlew.bat", "build.ps1",
    "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties", "app/build.gradle",
)

# Replace only the known photo insertion order. Both variants use the current
# statements and keep classification, capture dates, batching and pruning intact.
CURRENT = '''                    // Avoid rewriting the capture and directory indexes when only the scan token or access time changed.
                    if(refreshing && (updateExisting(touch,entry) || updateExisting(update,entry)))continue;
                    bind(add, entry);
                    add.bindLong(8, next);
                    add.bindString(9,parentKey(entry.parentId));
                    bindTimes(add,10,entry);
                    if(add.executeInsert()==-1){
                        // A document provider can report the same native ID more than once.
                        if(!refreshing && updateExisting(update,entry))continue;
                        throw new IOException("索引序号冲突");
                    }'''

REFERENCE = '''                    bind(add, entry);
                    add.bindLong(8, next);
                    add.bindString(9,parentKey(entry.parentId));
                    bindTimes(add,10,entry);
                    if(add.executeInsert()==-1){
                        if((refreshing && updateExisting(touch,entry)) || updateExisting(update,entry))continue;
                        throw new IOException("索引序号冲突");
                    }'''


def project_inputs():
    inputs = {Path(name) for name in BUILD_INPUTS}
    # This project uses Java source, drawable/value XML and AndroidManifest.xml.
    # Refuse new file types instead of silently dropping a new build input.
    for path in (ROOT / "app/src").rglob("*"):
        if path.is_symlink():
            raise RuntimeError(f"Android 源目录含符号链接，请先核对：{path.name}")
        if path.is_file():
            if path.suffix.lower() not in {".java", ".xml", ".webp", ".png", ".jpg", ".jpeg"}:
                raise RuntimeError(f"出现未覆盖的 Android 源文件类型：{path.suffix}")
            inputs.add(path.relative_to(ROOT))
    for relative in inputs:
        source = ROOT / relative
        if not source.is_file() or source.resolve() != source:
            raise RuntimeError(f"构建输入缺失或指向项目外：{relative}")
    return sorted(inputs)


def make_reference():
    source = (ROOT / INDEX).read_bytes()
    newline = "\r\n" if b"\r\n" in source else "\n"
    current = CURRENT.replace("\n", newline).encode("utf-8")
    reference = REFERENCE.replace("\n", newline).encode("utf-8")
    if source.count(current) != 1 or reference in source:
        raise RuntimeError("现行写入算法已变化，请复核参考版本再比较。")
    changed = source.replace(current, reference, 1)
    inputs = project_inputs()
    temp_root = Path(os.environ.get("TEMP") or tempfile.gettempdir()).resolve()
    output = Path(tempfile.mkdtemp(prefix="PicBranch-index-reference-", dir=temp_root))
    for relative in inputs:
        target = output / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        if relative == INDEX:
            target.write_bytes(changed)
        else:
            shutil.copy2(ROOT / relative, target)

    actual = {p.relative_to(output) for p in output.rglob("*") if p.is_file()}
    if actual != set(inputs):
        raise RuntimeError("参考工程的构建输入集合不同")
    differences = {p for p in inputs if (ROOT / p).read_bytes() != (output / p).read_bytes()}
    written = (output / INDEX).read_bytes()
    if differences != {INDEX} or written.count(reference) != 1 or written.replace(reference, current, 1) != source:
        raise RuntimeError("校验失败，参考工程不满足单模块替换条件")

    print(f"已校验 {len(inputs)} 个输入，唯一差异 {INDEX.as_posix()}", file=sys.stderr)
    print("product_sha256=" + hashlib.sha256(source).hexdigest(), file=sys.stderr)
    print("reference_sha256=" + hashlib.sha256(written).hexdigest(), file=sys.stderr)
    return output


if __name__ == "__main__":
    print(make_reference())
