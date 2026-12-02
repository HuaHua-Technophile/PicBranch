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

# Require the complete known implementation before substituting the reference writer.
# Changes outside this block are copied unchanged, including traversal, batching and pruning.
CURRENT = '''                 SQLiteStatement update = db.compileStatement(
                    "UPDATE images SET name=?3,mime=?4,bytes=?5,modified=?6,seen=?7,parent=?8 "
                            + "WHERE source=?1 AND id=?2");
                 SQLiteStatement folder = db.compileStatement("INSERT OR REPLACE INTO folders(source,id,parent,name,seen) VALUES(?,?,?,?,?)")) {
                int next = activeCount(db, key, token);
                int original = next;
                for (Entry entry : entries) {
                    cancel.check();
                    if (entry.directory) {
                        folder.bindString(1,key); folder.bindString(2,entry.id);
                        folder.bindString(3,parentKey(entry.parentId)); folder.bindString(4,entry.name);
                        folder.bindString(5,token); folder.executeInsert();
                        continue;
                    }
                    first = false;
                    // Most refreshes revisit unchanged IDs. Update metadata and mark seen
                    // with one primary-key seek. Final publication reloads changed metadata.
                    bind(update, entry);
                    update.bindString(8,parentKey(entry.parentId));
                    if (update.executeUpdateDelete() != 0) continue;
                    bind(add, entry);
                    add.bindLong(8, next);
                    add.bindString(9,parentKey(entry.parentId));
                    if (add.executeInsert() == -1) throw new IOException("索引序号冲突");
                    next++;
                    dirty = true;
                }'''

REFERENCE = '''                 SQLiteStatement update = db.compileStatement(
                    "UPDATE images SET name=?3,mime=?4,bytes=?5,modified=?6,seen=?7,parent=?8 "
                            + "WHERE source=?1 AND id=?2 AND (name<>?3 OR mime<>?4 OR bytes<>?5 OR modified<>?6 OR parent IS NOT ?8)");
                 SQLiteStatement mark = db.compileStatement("UPDATE images SET seen=?3 WHERE source=?1 AND id=?2 AND seen<>?3");
                 SQLiteStatement folder = db.compileStatement("INSERT OR REPLACE INTO folders(source,id,parent,name,seen) VALUES(?,?,?,?,?)")) {
                int next = activeCount(db, key, token);
                int original = next;
                for (Entry entry : entries) {
                    cancel.check();
                    if (entry.directory) {
                        folder.bindString(1,key); folder.bindString(2,entry.id);
                        folder.bindString(3,parentKey(entry.parentId)); folder.bindString(4,entry.name);
                        folder.bindString(5,token); folder.executeInsert();
                        continue;
                    }
                    first = false;
                    bind(add, entry);
                    add.bindLong(8, next);
                    add.bindString(9,parentKey(entry.parentId));
                    if (add.executeInsert() != -1) {
                        next++;
                        dirty = true;
                    } else {
                        bind(update, entry);
                        update.bindString(8,parentKey(entry.parentId));
                        if (update.executeUpdateDelete() == 0) {
                            mark.bindString(1,key);
                            mark.bindString(2,entry.id);
                            mark.bindString(3,token);
                            mark.executeUpdateDelete();
                        } else dirty=true;
                    }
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
