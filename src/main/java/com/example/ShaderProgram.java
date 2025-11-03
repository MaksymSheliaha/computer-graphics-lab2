package com.example;


import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.lwjgl.opengl.GL20.*;

public class ShaderProgram {
    private final int programId;

    public ShaderProgram(String vertexPath, String fragmentPath) {
        programId = glCreateProgram();
        int vs = loadShader(vertexPath, GL_VERTEX_SHADER);
        int fs = loadShader(fragmentPath, GL_FRAGMENT_SHADER);

        glAttachShader(programId, vs);
        glAttachShader(programId, fs);
        glLinkProgram(programId);

        if (glGetProgrami(programId, GL_LINK_STATUS) == GL_FALSE) {
            throw new RuntimeException("Shader link failed: " + glGetProgramInfoLog(programId));
        }

        glDeleteShader(vs);
        glDeleteShader(fs);
    }

    private int loadShader(String filePath, int type) {
        String source;
        try {
            source = Files.readString(Paths.get(filePath));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read shader: " + filePath, e);
        }

        int shaderId = glCreateShader(type);
        glShaderSource(shaderId, source);
        glCompileShader(shaderId);

        if (glGetShaderi(shaderId, GL_COMPILE_STATUS) == GL_FALSE) {
            throw new RuntimeException("Shader compile failed (" + filePath + "): " + glGetShaderInfoLog(shaderId));
        }
        return shaderId;
    }

    public void use() {
        glUseProgram(programId);
    }

    public void setUniformMatrix4(String name, FloatBuffer matrix) {
        int loc = glGetUniformLocation(programId, name);
        if (loc != -1) {
            glUniformMatrix4fv(loc, false, matrix);
        }
    }

    public void setUniform3f(String name, float x, float y, float z) {
        int location = glGetUniformLocation(programId, name);
        if (location != -1) {
            glUniform3f(location, x, y, z);
        }
    }


    public void cleanup() {
        glDeleteProgram(programId);
    }
}
