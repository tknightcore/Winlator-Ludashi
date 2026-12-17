#pragma once

#include <algorithm>
#include <array>
#include <chrono>
#include <cstddef>
#include <cmath>
#include <cstdint>

namespace ludashi::x11 {

// Measures producer Present cadence, not physical display scanout cadence.
// The caller must feed only Presents belonging to the selected game window.
class NativeGameFrameProfiler {
public:
    using Clock = std::chrono::steady_clock;

    struct Snapshot {
        double fps{};
        double averageFrameMs{};
        double p95FrameMs{};
        double maximumFrameMs{};
        uint64_t samples{};
        uint64_t slowFrames{};
    };

    bool Record(Clock::time_point now, double refreshHz, Snapshot& output) {
        if (!started_) {
            previous_ = now;
            windowStart_ = now;
            started_ = true;
            return false;
        }

        const auto interval = std::chrono::duration_cast<std::chrono::nanoseconds>(now - previous_).count();
        previous_ = now;
        if (interval <= 0) return false;

        const auto ns = static_cast<uint64_t>(interval);
        totalNs_ += ns;
        ++count_;
        maximumNs_ = std::max(maximumNs_, ns);
        samples_[sampleIndex_++ % samples_.size()] = ns;
        sampleCount_ = std::min(sampleCount_ + 1, samples_.size());

        const double thresholdNs = refreshHz > 1.0 && std::isfinite(refreshHz)
            ? (1.0e9 / refreshHz) * 1.5 : 25.0e6;
        if (double(ns) > thresholdNs) ++slowFrames_;

        const double elapsed = std::chrono::duration<double>(now - windowStart_).count();
        if (elapsed < 1.0) return false;

        output.fps = double(count_) / elapsed;
        output.averageFrameMs = double(totalNs_) / double(count_) / 1.0e6;
        output.maximumFrameMs = double(maximumNs_) / 1.0e6;
        output.samples = count_;
        output.slowFrames = slowFrames_;

        auto sorted = samples_;
        std::sort(sorted.begin(), sorted.begin() + sampleCount_);
        const std::size_t percentileIndex = sampleCount_ ? ((sampleCount_ - 1) * 95) / 100 : 0;
        output.p95FrameMs = sampleCount_ ? double(sorted[percentileIndex]) / 1.0e6 : 0.0;

        windowStart_ = now;
        totalNs_ = maximumNs_ = count_ = slowFrames_ = 0;
        sampleCount_ = sampleIndex_ = 0;
        return true;
    }

    void Reset() {
        previous_ = windowStart_ = {};
        started_ = false;
        totalNs_ = maximumNs_ = count_ = slowFrames_ = 0;
        sampleCount_ = sampleIndex_ = 0;
        samples_.fill(0);
    }

private:
    Clock::time_point previous_{}, windowStart_{};
    bool started_{};
    std::array<uint64_t, 120> samples_{};
    std::size_t sampleCount_{}, sampleIndex_{};
    uint64_t totalNs_{}, maximumNs_{}, count_{}, slowFrames_{};
};

} // namespace ludashi::x11
