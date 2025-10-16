> 基于OT算法的多人协同,
> **公司项目需要用到多人实时协同方案，做的一些调研和实践。**

# OT-Java - Operational Transformation 协同算法实现

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

## 项目简介

OT-Java 是一个基于 Operational Transformation（操作转换）算法的 Java 实现，专门用于支持多人实时协同编辑场景。该项目提供了完整的协同编辑框架，包括操作变换、冲突解决、撤销重做等功能。

该系统主要用于支持画布类应用的实时协同，如协同绘图、协同设计等场景。

## 核心功能

- **Operational Transformation 算法实现**：基于版本控制的操作转换算法，确保并发操作的一致性
- **多操作类型支持**：
  - 添加元素 (ADD_ELEMENT)
  - 删除元素 (DELETE_ELEMENT)
  - 移动元素 (MOVE_ELEMENT)
  - 调整元素大小 (RESIZE_ELEMENT)
  - 更新元素 (UPDATE_ELEMENT)
- **实时协同通信**：基于 WebSocket 的实时消息传递
- **撤销/重做机制**：支持操作的撤销和重做功能
- **光标位置同步**：实时同步其他用户的光标位置
- **操作合并优化**：自动合并短时间内相似操作，提升用户体验

## 技术架构

### 核心组件

1. **ConflictResolver**：冲突解决器接口，定义了冲突检测和解决的方法
2. **OperationalTransformationConflictResolver**：基于 OT 算法的冲突解决器实现
3. **OperationMessageHandler**：操作消息处理器，处理各种 WebSocket 消息
4. **EnhancedUndoRedoManager**：增强版撤销重做管理器
5. **CollaborativeSessionManager**：协同会话管理器，管理用户会话和消息广播

### 数据模型

- **CanvasMessageDto**：画布消息传输对象，封装所有协同操作消息
- **ElementOperationDto**：元素操作数据传输对象，表示具体的操作内容
- **UserCursor**：用户光标位置信息

## 算法原理

### Operational Transformation (OT)

本项目采用基于版本控制的 OT 算法实现：

1. 每个操作都有一个版本号
2. 当操作版本落后于当前版本时，需要进行操作转换
3. 通过历史操作记录，将旧操作转换为与当前状态兼容的新操作

### 冲突解决流程

```mermaid
graph TB
    A[接收客户端操作] --> B{检查操作版本}
    B -->|版本过旧| C[获取并发操作历史]
    C --> D[依次进行操作转换]
    D --> E[更新操作版本]
    B -->|版本一致| F[直接执行操作]
    E --> G[注册操作到历史记录]
    F --> G
    G --> H[广播给其他用户]
```

## 项目结构

```
src/main/java/com/cdfeih/ot/java
├── config                  # 配置类
├── dto                     # 数据传输对象
├── enums                   # 枚举类
├── handler                 # 消息处理器
├── manager                 # 管理器类
├── service                 # 业务服务接口及实现
├── utils                   # 工具类
└── OtJavaApplication.java  # 应用启动类
```

## 快速开始

### 环境要求

- Java 21+
- Maven 3.6+
- Spring Boot 3.3+

### 构建项目

```bash
mvn clean install
```

### 运行项目

```bash
mvn spring-boot:run
```

或

```bash
java -jar target/ot-java-1.0-SNAPSHOT.jar
```

## 使用示例

### 客户端连接

客户端通过 WebSocket 连接到服务器：

```javascript
const socket = new WebSocket('ws://localhost:8080/canvas');

socket.onopen = function(event) {
    // 加入项目
    const joinMessage = {
        projectId: 12345,
        type: "JOIN_PROJECT",
        userId: 1001
    };
    socket.send(JSON.stringify(joinMessage));
};
```

### 发送操作

```javascript
// 发送元素操作
const operation = {
    projectId: 12345,
    type: "OPERATION_ELEMENT",
    data: {
        action: "ADD_ELEMENT",
        newData: {
            // 元素数据
        },
        oldData: {
            // 反向操作数据
        }
    }
};
socket.send(JSON.stringify(operation));
```

## 扩展开发

### 添加新的操作类型

1. 在 `OperactionActionEnum` 中添加新的操作类型枚举
2. 创建对应的 Service 接口及实现类
3. 在 `transformOperation` 方法中添加相应的处理逻辑

### 自定义冲突解决策略

可以通过实现 `ConflictResolver` 接口来自定义冲突解决策略，或扩展现有的 `OperationalTransformationConflictResolver` 类。

## 性能优化

1. **操作合并**：系统会自动合并短时间内对同一元素的移动或调整大小操作
2. **历史记录维护**：限制历史操作记录数量，避免内存溢出
3. **栈大小控制**：限制撤销/重做栈大小，优化内存使用

## 注意事项

1. 所有操作必须包含反向操作数据（oldData），用于撤销功能
2. 添加元素操作需要填充 dataId 字段，用于操作跟踪
3. 系统基于版本号进行冲突检测，请确保客户端正确维护版本信息

## 特殊说明

该项目诞生是基于公司项目中需要实时协同需求，基于调研的结果OT，做的一个demo代码，用于验证。

## 许可证

本项目采用 Apache License 2.0 许可证，详情请见 [LICENSE](LICENSE) 文件。