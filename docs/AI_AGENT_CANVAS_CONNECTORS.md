# AI Agent Canvas Connectors

The workflow canvas now shows three quick-add docks underneath each AI Agent node:

- **Chat Model** adds an AI Model node and connects its AI Model output to the Agent's model input.
- **Memory** adds a Memory node and connects it to the Agent's memory input.
- **Tool** adds an HTTP Request node as an Agent Tool and connects it to the Agent's tool input.

Each dock also acts as a typed connection target for dragging an existing compatible node onto it. Flow, MCP Tool, and Knowledge ports remain on the Agent's left edge.

After using a plus button, LWflow opens the new node inspector so its model, memory, or tool settings can be completed.
