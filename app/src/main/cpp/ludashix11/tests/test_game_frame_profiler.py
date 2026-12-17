#!/usr/bin/env python3
"""Exercise the production game Present cadence profiler with deterministic timestamps."""
import os
import pathlib
import subprocess
import tempfile

root = pathlib.Path(__file__).resolve().parents[6]
header = root / "app/src/main/cpp/ludashix11/include/native_game_frame_profiler.h"
source = r"""
#include "native_game_frame_profiler.h"
#include <cassert>
#include <cmath>
#include <iostream>
using namespace ludashi::x11;
int main() {
    NativeGameFrameProfiler profiler;
    NativeGameFrameProfiler::Snapshot s{};
    auto t = NativeGameFrameProfiler::Clock::time_point{};
    assert(!profiler.Record(t, 60.0, s));
    // 60 producer Presents at a steady 60 Hz over one second.
    for (int i = 1; i <= 60; ++i)
        profiler.Record(t + std::chrono::nanoseconds(i * 16666667LL), 60.0, s);
    assert(s.samples == 60);
    assert(std::abs(s.fps - 60.0) < 0.1);
    assert(std::abs(s.averageFrameMs - 16.666667) < 0.1);
    assert(s.slowFrames == 0);
    assert(s.p95FrameMs > 16.6 && s.p95FrameMs < 16.8);
    // A long frame is counted against the selected refresh budget.
    profiler.Reset();
    t = NativeGameFrameProfiler::Clock::time_point{};
    profiler.Record(t, 60.0, s);
    for (int i = 1; i <= 59; ++i)
        profiler.Record(t + std::chrono::nanoseconds(i * 16666667LL), 60.0, s);
    profiler.Record(t + std::chrono::nanoseconds(1100000000LL), 60.0, s);
    assert(s.slowFrames >= 1);
    assert(s.maximumFrameMs > 100.0);
    // Reset removes prior timing history.
    profiler.Reset();
    assert(!profiler.Record(t, 60.0, s));
    std::cout << "PASS: producer FPS, average/p95/max frame time, refresh-relative slow frames and reset\n";
}
"""
with tempfile.TemporaryDirectory(prefix="ludashi-game-profiler-") as directory:
    unit = pathlib.Path(directory) / "test.cpp"
    unit.write_text(source)
    binary = pathlib.Path(directory) / "test"
    subprocess.run([os.environ.get("CXX", "g++"), "-std=c++17", "-O2",
                    "-Wall", "-Wextra", "-Werror", "-I" + str(header.parent),
                    str(unit), "-o", str(binary)], check=True)
    subprocess.run([str(binary)], check=True)
