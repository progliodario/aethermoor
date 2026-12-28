#include "data/diagnostic_log.hpp"

#include <chrono>
#include <fstream>
#include <utility>

namespace aether {

DiagnosticLog::DiagnosticLog(std::filesystem::path file, std::size_t max_bytes)
    : file_(std::move(file)), max_bytes_(max_bytes), thread_([this] { worker(); }) {}

DiagnosticLog::~DiagnosticLog() {
    {
        std::lock_guard lock(mutex_);
        stopping_ = true;
    }
    if (thread_.joinable()) thread_.join();
}

void DiagnosticLog::event(std::string category, std::string name, std::string fields) {
    const auto now =
        std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::system_clock::now().time_since_epoch())
            .count();
    std::lock_guard lock(mutex_);
    if (pending_.size() < 4096) pending_.push_back(std::to_string(now) + " " + category + "/" + name + " " + fields);
}

void DiagnosticLog::worker() {
    for (;;) {
        std::vector<std::string> batch;
        {
            std::lock_guard lock(mutex_);
            batch.swap(pending_);
            if (stopping_ && batch.empty()) return;
        }
        if (batch.empty()) {
            std::this_thread::sleep_for(std::chrono::milliseconds(200));
            continue;
        }
        std::error_code ec;
        std::filesystem::create_directories(file_.parent_path(), ec);
        std::uintmax_t bytes = std::filesystem::exists(file_, ec) ? std::filesystem::file_size(file_, ec) : 0;
        std::uintmax_t incoming = 0;
        for (const auto& line : batch) incoming += line.size() + 1;
        if (bytes + incoming > max_bytes_) {
            const auto previous = file_.parent_path() / "diagnostics.previous.log";
            std::filesystem::remove(previous, ec);
            std::filesystem::rename(file_, previous, ec);
        }
        std::ofstream out(file_, std::ios::binary | std::ios::app);
        for (const auto& line : batch) out << line << '\n';
    }
}

}  // namespace aether
