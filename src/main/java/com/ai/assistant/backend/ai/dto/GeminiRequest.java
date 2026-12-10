package com.ai.assistant.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class GeminiRequest {

    private SystemInstruction systemInstruction;
    private List<Content> contents;
    private List<Tool> tools;

    public GeminiRequest() {}

    public GeminiRequest(SystemInstruction systemInstruction, List<Content> contents, List<Tool> tools) {
        this.systemInstruction = systemInstruction;
        this.contents = contents;
        this.tools = tools;
    }

    public static Builder builder() {
        return new Builder();
    }

    public SystemInstruction getSystemInstruction() { return systemInstruction; }
    public void setSystemInstruction(SystemInstruction systemInstruction) { this.systemInstruction = systemInstruction; }

    public List<Content> getContents() { return contents; }
    public void setContents(List<Content> contents) { this.contents = contents; }

    public List<Tool> getTools() { return tools; }
    public void setTools(List<Tool> tools) { this.tools = tools; }

    public static class Builder {
        private SystemInstruction systemInstruction;
        private List<Content> contents;
        private List<Tool> tools;

        public Builder systemInstruction(SystemInstruction systemInstruction) { this.systemInstruction = systemInstruction; return this; }
        public Builder contents(List<Content> contents) { this.contents = contents; return this; }
        public Builder tools(List<Tool> tools) { this.tools = tools; return this; }
        public GeminiRequest build() { return new GeminiRequest(systemInstruction, contents, tools); }
    }

    public static class SystemInstruction {
        private List<Part> parts;

        public SystemInstruction() {}
        public SystemInstruction(List<Part> parts) { this.parts = parts; }

        public static Builder builder() { return new Builder(); }

        public List<Part> getParts() { return parts; }
        public void setParts(List<Part> parts) { this.parts = parts; }

        public static class Builder {
            private List<Part> parts;
            public Builder parts(List<Part> parts) { this.parts = parts; return this; }
            public SystemInstruction build() { return new SystemInstruction(parts); }
        }
    }

    public static class Content {
        private String role; // "user" or "model"
        private List<Part> parts;

        public Content() {}
        public Content(String role, List<Part> parts) {
            this.role = role;
            this.parts = parts;
        }

        public static Builder builder() { return new Builder(); }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public List<Part> getParts() { return parts; }
        public void setParts(List<Part> parts) { this.parts = parts; }

        public static class Builder {
            private String role;
            private List<Part> parts;
            public Builder role(String role) { this.role = role; return this; }
            public Builder parts(List<Part> parts) { this.parts = parts; return this; }
            public Content build() { return new Content(role, parts); }
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Part {
        private String text;
        private FunctionCall functionCall;
        private FunctionResponse functionResponse;

        public Part() {}
        public Part(String text, FunctionCall functionCall, FunctionResponse functionResponse) {
            this.text = text;
            this.functionCall = functionCall;
            this.functionResponse = functionResponse;
        }

        public static Builder builder() { return new Builder(); }

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }

        public FunctionCall getFunctionCall() { return functionCall; }
        public void setFunctionCall(FunctionCall functionCall) { this.functionCall = functionCall; }

        public FunctionResponse getFunctionResponse() { return functionResponse; }
        public void setFunctionResponse(FunctionResponse functionResponse) { this.functionResponse = functionResponse; }

        public static class Builder {
            private String text;
            private FunctionCall functionCall;
            private FunctionResponse functionResponse;

            public Builder text(String text) { this.text = text; return this; }
            public Builder functionCall(FunctionCall functionCall) { this.functionCall = functionCall; return this; }
            public Builder functionResponse(FunctionResponse functionResponse) { this.functionResponse = functionResponse; return this; }
            public Part build() { return new Part(text, functionCall, functionResponse); }
        }
    }

    public static class FunctionCall {
        private String name;
        private Map<String, Object> args;

        public FunctionCall() {}
        public FunctionCall(String name, Map<String, Object> args) {
            this.name = name;
            this.args = args;
        }

        public static Builder builder() { return new Builder(); }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public Map<String, Object> getArgs() { return args; }
        public void setArgs(Map<String, Object> args) { this.args = args; }

        public static class Builder {
            private String name;
            private Map<String, Object> args;
            public Builder name(String name) { this.name = name; return this; }
            public Builder args(Map<String, Object> args) { this.args = args; return this; }
            public FunctionCall build() { return new FunctionCall(name, args); }
        }
    }

    public static class FunctionResponse {
        private String name;
        private Map<String, Object> response;

        public FunctionResponse() {}
        public FunctionResponse(String name, Map<String, Object> response) {
            this.name = name;
            this.response = response;
        }

        public static Builder builder() { return new Builder(); }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public Map<String, Object> getResponse() { return response; }
        public void setResponse(Map<String, Object> response) { this.response = response; }

        public static class Builder {
            private String name;
            private Map<String, Object> response;
            public Builder name(String name) { this.name = name; return this; }
            public Builder response(Map<String, Object> response) { this.response = response; return this; }
            public FunctionResponse build() { return new FunctionResponse(name, response); }
        }
    }

    public static class Tool {
        private List<FunctionDeclaration> functionDeclarations;

        public Tool() {}
        public Tool(List<FunctionDeclaration> functionDeclarations) {
            this.functionDeclarations = functionDeclarations;
        }

        public static Builder builder() { return new Builder(); }

        public List<FunctionDeclaration> getFunctionDeclarations() { return functionDeclarations; }
        public void setFunctionDeclarations(List<FunctionDeclaration> functionDeclarations) { this.functionDeclarations = functionDeclarations; }

        public static class Builder {
            private List<FunctionDeclaration> functionDeclarations;
            public Builder functionDeclarations(List<FunctionDeclaration> functionDeclarations) { this.functionDeclarations = functionDeclarations; return this; }
            public Tool build() { return new Tool(functionDeclarations); }
        }
    }

    public static class FunctionDeclaration {
        private String name;
        private String description;
        private Map<String, Object> parameters;

        public FunctionDeclaration() {}
        public FunctionDeclaration(String name, String description, Map<String, Object> parameters) {
            this.name = name;
            this.description = description;
            this.parameters = parameters;
        }

        public static Builder builder() { return new Builder(); }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Map<String, Object> getParameters() { return parameters; }
        public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }

        public static class Builder {
            private String name;
            private String description;
            private Map<String, Object> parameters;
            public Builder name(String name) { this.name = name; return this; }
            public Builder description(String description) { this.description = description; return this; }
            public Builder parameters(Map<String, Object> parameters) { this.parameters = parameters; return this; }
            public FunctionDeclaration build() { return new FunctionDeclaration(name, description, parameters); }
        }
    }
}