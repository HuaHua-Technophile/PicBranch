"""Host SQLite pagination microbenchmark. Usage: python tests/index/bench_page.py"""

import random
import sqlite3
import statistics
import time


def main():
    rows, page_size = 100_000, 128
    database = sqlite3.connect(":memory:")
    database.execute(
        "CREATE TABLE images(source TEXT, id TEXT, slot INTEGER, name TEXT, "
        "mime TEXT, bytes INTEGER, modified INTEGER, seen TEXT, "
        "PRIMARY KEY(source,id), UNIQUE(source,slot))"
    )
    numbers = list(range(rows))
    random.Random(319).shuffle(numbers)
    database.executemany(
        "INSERT INTO images VALUES(?,?,?,?,?,?,?,?)",
        (("r", str(i), i, f"{i}.jpg", "image/jpeg", 10, 20, "s") for i in numbers),
    )
    database.commit()
    projection = "SELECT id,name,mime,bytes,modified FROM images WHERE source=? "
    offset_query = projection + "ORDER BY slot LIMIT ? OFFSET ?"
    slot_query = projection + "AND slot>=? ORDER BY slot LIMIT ?"
    print("sqlite", sqlite3.sqlite_version, "rows", rows, "warm cache, window", page_size)
    for start in (128, 50_000, 99_840):
        expected = [(str(i), f"{i}.jpg", "image/jpeg", 10, 20)
                    for i in range(start, start + page_size)]
        queries = [("offset", offset_query, ("r", page_size, start)),
                   ("slot", slot_query, ("r", start, page_size))]
        for label, sql, args in queries:
            assert database.execute(sql, args).fetchall() == expected
        timings = {label: [] for label, _, _ in queries}
        for run in range(30):
            for label, sql, args in queries[::1 if run % 2 == 0 else -1]:
                before = time.perf_counter_ns()
                database.execute(sql, args).fetchall()
                timings[label].append((time.perf_counter_ns() - before) / 1e6)
        for label, sql, args in queries:
            plan = database.execute("EXPLAIN QUERY PLAN " + sql, args).fetchone()[-1]
            print(start, label, f"{statistics.median(timings[label]):.3f} ms", plan)
    database.close()


if __name__ == "__main__":
    main()
