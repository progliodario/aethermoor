#pragma once

#include <cstddef>
#include <filesystem>
#include <mutex>
#include <string>
#include <thread>
#include <vector>

namespace aether {

// Bounded asynchronous local trace for performance investigations; no network or telemetry.
class DiagnosticLog {
public:
    explicit DiagnosticLog(std::filesystem::path file, std::size_t max_bytes = 2U * 1024U * 1024U);
    ~DiagnosticLog();
    DiagnosticLog(const DiagnosticLog&) = delete;
    DiagnosticLog& operator=(const DiagnosticLog&) = delete;
    void event(std::string category, std::string name, std::string fields = {});

private:
    void worker();
    std::filesystem::path file_;
    std::size_t max_bytes_;
    std::mutex mutex_;
    std::vector<std::string> pending_;
    bool stopping_ = false;
    std::thread thread_;
};

}  // namespace aether
