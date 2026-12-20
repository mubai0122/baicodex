/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

#pragma once
#include <cstdint>
#include <functional>
#include <string>
#include "quickjs.h"
namespace jsrt {
/**宿主工具桥：工具名 + JSON 参数 → 结果文本（"OK\n..." / "ERR\n..."），由 Kotlin 侧实现 */
using HostCall = std::function<std::string(const std::string &name, const std::string &argsJson)>;
struct Result {
    bool ok = true;
    std::string text;
};
class Engine {
public:
    Engine() = default;
    ~Engine();
    Engine(const Engine &) = delete;
    Engine &operator=(const Engine &) = delete;
    /**建运行时：内存上限 MB、栈上限 KB；失败返回 false */
    bool open(int memMb, int stackKb);
    void close();
    bool ready() const { return ctx_ != nullptr; }
    void setHost(HostCall fn) { host_ = std::move(fn); }
    /**执行脚本：超时由中断处理器打断，返回值与 console 输出一起带出 */
    Result eval(const std::string &code, const std::string &filename, int timeoutMs);
    /**已注册工具清单：[{name,description,parameters}]，没有就是 [] */
    std::string toolList();
    /**调已注册工具：把 argsJson 交给脚本里的 run(args) */
    Result callTool(const std::string &name, const std::string &argsJson, int timeoutMs);
    /**脚本注册过哪些工具名（判断工具是否属于 JS 侧）*/
    bool hasTool(const std::string &name);
    /**
     * 把一个媒体会话绑到本引擎上，随后全局对象里会出现 media。
     *
     * 会话指针由调用方持有并负责关闭；本引擎只借用，不释放。同一引擎同时只能绑一个会话，
     * 因为一次渲染就是一个脚本、一个画布。传空解绑。
     */
    void bindMedia(void *session);
private:
    static JSValue fnCall(JSContext *ctx, JSValueConst thisVal, int argc, JSValueConst *argv);
    static JSValue fnLog(JSContext *ctx, JSValueConst thisVal, int argc, JSValueConst *argv);
    static JSValue fnRegister(JSContext *ctx, JSValueConst thisVal, int argc, JSValueConst *argv);
    static JSValue fnMediaOp(JSContext *ctx, JSValueConst thisVal, int argc, JSValueConst *argv);
    static JSValue fnMediaInfo(JSContext *ctx, JSValueConst thisVal, int argc, JSValueConst *argv);
    static int onTick(JSRuntime *rt, void *opaque);
    void arm(int timeoutMs);
    void disarm() { deadline_ = 0; }
    bool timedOut() const;
    JSValue toolsArray();
    std::string exceptionText();
    std::string stringify(JSValueConst v);
    JSRuntime *rt_ = nullptr;
    JSContext *ctx_ = nullptr;
    /**借用中的媒体会话，见 bindMedia；本类不释放它 */
    void *media_ = nullptr;
    HostCall host_;
    int64_t deadline_ = 0;
    int depth_ = 0;
    int lastTimeout_ = 0;
    std::string log_;
};
} //jsrt 命名空间