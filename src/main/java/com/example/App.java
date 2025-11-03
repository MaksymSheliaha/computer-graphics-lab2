package com.example;

import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.NULL;

public class App {

    private long window;
    private ShaderProgram shader;

    private Mesh function, octahedron, torus;

    private float cameraAngleX = 0;
    private float cameraAngleY = 0;
    private float cameraDistance = 15;
    private boolean isPerspective = true;

    private static final float MOVE_SPEED = 0.02f; // rotation speed (WASD)
    private static final float PAN_SPEED = 0.05f;  // panning speed (arrows)
    private static final float ZOOM_SPEED = 0.5f;  // zoom speed (+/-)
    private static final float MIN_DISTANCE = 1.0f;
    private static final float MAX_DISTANCE = 200.0f;

    private final Vector3f center = new Vector3f(0, 0, 0);


    public static void main(String[] args) {
        new App().run();
    }

    private void run() {
        init();
        loop();
        cleanup();
    }

    private void init() {
        glfwInit();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_DEPTH_BITS, 24);

        window = glfwCreateWindow(800, 800, "Cool camera make womp-womp", NULL, NULL);
        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        glfwShowWindow(window);
        GL.createCapabilities();

        shader = new ShaderProgram("src/main/resources/shaders/basic.vs",
                "src/main/resources/shaders/basic.fs");

        shader.use();

        function = generateFunction(100, 0.2f);
        octahedron = generateOctahedron(1f);
        torus = generateTorus(0.5f, 1.0f, 20, 20);

        glEnable(GL_DEPTH_TEST);
        glfwSetFramebufferSizeCallback(window, App::resize);
        glClearColor(0.08f, 0.08f, 0.1f, 1.0f);
    }

    private void loop() {
        while (!glfwWindowShouldClose(window)) {
            pollInput();

            glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

            Matrix4f projection = new Matrix4f();
            float aspect;

            try (MemoryStack stack = stackPush()) {
                IntBuffer pw = stack.mallocInt(1);
                IntBuffer ph = stack.mallocInt(1);
                glfwGetFramebufferSize(window, pw, ph);
                int w = Math.max(1, pw.get(0));
                int h = Math.max(1, ph.get(0));
                aspect = (float) w / h;
            }
            if (isPerspective)
                projection.perspective((float) Math.toRadians(45), aspect, 0.1f, 100f);
            else
                projection.ortho(-10 * aspect, 10 * aspect, -10, 10, -50, 100);

            CameraBasis cam = getCameraBasis();
            Matrix4f view = new Matrix4f().lookAt(cam.eye, new Vector3f(center), cam.up);

            glPolygonMode(GL_FRONT_AND_BACK, GL_FILL);

            shader.setUniform3f("uColor", 0, 1, 0);
            renderMesh(function, view, projection, new Vector3f(0, -5, 0));

            shader.setUniform3f("uColor", 1, 0, 0);
            renderMesh(octahedron, view, projection, new Vector3f(0, 0, 0));

            glPolygonMode(GL_FRONT_AND_BACK, GL_LINE);
            glLineWidth(1.5f);

            shader.setUniform3f("uColor", 0, 0, 0);
            renderMesh(octahedron, view, projection, new Vector3f(0, 0, 0));

            shader.setUniform3f("uColor", 0, 0, 1);
            renderMesh(torus, view, projection, new Vector3f(0, 5, 0));

            glfwSwapBuffers(window);
            glfwPollEvents();
        }
    }

    private void renderMesh(Mesh mesh, Matrix4f view, Matrix4f projection, Vector3f pos) {
        Matrix4f model = new Matrix4f().translate(pos);
        Matrix4f mvp = new Matrix4f(projection).mul(view).mul(model);
        try (MemoryStack stack = stackPush()) {
            FloatBuffer fb = stack.mallocFloat(16);
            mvp.get(fb);
            shader.setUniformMatrix4("uMVP", fb);
        }
        mesh.render();
    }

    private static void resize(long window, int width, int height){
        glViewport(0, 0, width, height);
    }

    private void pollInput() {

        if (glfwGetKey(window, GLFW_KEY_ESCAPE) == GLFW_PRESS) glfwSetWindowShouldClose(window, true);

        if (glfwGetKey(window, GLFW_KEY_P) == GLFW_PRESS) isPerspective = true;
        if (glfwGetKey(window, GLFW_KEY_O) == GLFW_PRESS) isPerspective = false;

        if (glfwGetKey(window, GLFW_KEY_A) == GLFW_PRESS){
            cameraAngleX -= MOVE_SPEED;
        }
        if (glfwGetKey(window, GLFW_KEY_D) == GLFW_PRESS){
            cameraAngleX += MOVE_SPEED;
        }
        if (glfwGetKey(window, GLFW_KEY_W) == GLFW_PRESS) {
            cameraAngleY += MOVE_SPEED;
        }
        if (glfwGetKey(window, GLFW_KEY_S) == GLFW_PRESS) {
            cameraAngleY -= MOVE_SPEED;
        }

        if (glfwGetKey(window, GLFW_KEY_LEFT) == GLFW_PRESS) pan(-PAN_SPEED, 0);
        if (glfwGetKey(window, GLFW_KEY_RIGHT) == GLFW_PRESS) pan(PAN_SPEED, 0);
        if (glfwGetKey(window, GLFW_KEY_UP) == GLFW_PRESS) pan(0, PAN_SPEED);
        if (glfwGetKey(window, GLFW_KEY_DOWN) == GLFW_PRESS) pan(0, -PAN_SPEED);

        if (glfwGetKey(window, GLFW_KEY_MINUS) == GLFW_PRESS || glfwGetKey(window, GLFW_KEY_KP_SUBTRACT) == GLFW_PRESS)
            cameraDistance = Math.min(MAX_DISTANCE, cameraDistance + ZOOM_SPEED);
        if (glfwGetKey(window, GLFW_KEY_EQUAL) == GLFW_PRESS || glfwGetKey(window, GLFW_KEY_KP_ADD) == GLFW_PRESS)
            cameraDistance = Math.max(MIN_DISTANCE, cameraDistance - ZOOM_SPEED);

        if (cameraAngleX > Math.PI * 4) cameraAngleX -= (float) (Math.PI * 4);
        if (cameraAngleX < -Math.PI * 4) cameraAngleX += (float) (Math.PI * 4);
        if (cameraAngleY > Math.PI) cameraAngleY -= (float) (2*Math.PI);
        if (cameraAngleY < -Math.PI) cameraAngleY += (float) (2*Math.PI);
    }


    private void pan(float dx, float dy) {

        CameraBasis cam = getCameraBasis();
        float scale = isPerspective ? Math.max(0.1f, cameraDistance * 0.1f) : 1.0f;
        center.fma(dx * scale, cam.right).fma(dy * scale, cam.up);
    }

    private Mesh generateFunction(int grid, float step) {
        int vertexCount = (grid + 1) * (grid + 1);
        int indexCount = grid * grid * 6;

        float[] vertices = new float[vertexCount * 3];
        int[] indices = new int[indexCount];

        int v = 0;
        for (int x = 0; x <= grid; ++x) {
            for (int y = 0; y <= grid; ++y) {
                float px = (x - grid / 2f) * step;
                float py = (y - grid / 2f) * step;

                float pz = (float) Math.sqrt(px*py);

                vertices[v++] = px;
                vertices[v++] = pz;
                vertices[v++] = py;
            }
        }

        int idx = 0;
        for (int x = 0; x < grid; ++x) {
            for (int y = 0; y < grid; ++y) {
                int tl = x * (grid + 1) + y;
                int tr = tl + 1;
                int bl = tl + grid + 1;
                int br = bl + 1;

                indices[idx++] = tl;
                indices[idx++] = bl;
                indices[idx++] = br;

                indices[idx++] = tl;
                indices[idx++] = br;
                indices[idx++] = tr;
            }
        }

        return new Mesh(vertices, indices);
    }


    private Mesh generateOctahedron(float s) {

        float[] v = {
                -s, 0, -s,
                s, 0, -s,
                s, 0, s,
                -s, 0, s,
                0, -s,  0,
                0, s,  0,
        };
        int[] i = {
                0, 1, 4,
                1, 2, 4,
                2, 3, 4,
                3, 0, 4,
                0, 1, 5,
                1, 2, 5,
                2, 3, 5,
                3, 0, 5,
        };
        return new Mesh(v, i);
    }

    private Mesh generateTorus(float innerR, float outerR, int numC, int numT) {

        int vertexCount = (numC + 1) * (numT + 1);
        int indexCount = numC * numT * 6;

        float[] vertices = new float[vertexCount * 3];
        int[] indices = new int[indexCount];

        int v = 0;
        for (int i = 0; i <= numC; i++) {
            double theta = 2 * Math.PI * i / numC;
            double cx = Math.cos(theta);
            double cy = Math.sin(theta);

            for (int j = 0; j <= numT; j++) {
                double phi = 2 * Math.PI * j / numT;

                float x = (float) ((outerR + innerR * Math.cos(phi)) * cx);
                float y = (float) (innerR * Math.sin(phi));
                float z = (float) ((outerR + innerR * Math.cos(phi)) * cy);

                vertices[v++] = x;
                vertices[v++] = y;
                vertices[v++] = z;
            }
        }

        int idx = 0;
        for (int i = 0; i < numC; i++) {
            for (int j = 0; j < numT; j++) {
                int first = i * (numT + 1) + j;
                int second = first + numT + 1;

                indices[idx++] = first;
                indices[idx++] = second;
                indices[idx++] = first + 1;

                indices[idx++] = second;
                indices[idx++] = second + 1;
                indices[idx++] = first + 1;
            }
        }

        return new Mesh(vertices, indices);
    }

    private void cleanup() {
        shader.cleanup();
        function.cleanup();
        octahedron.cleanup();
        torus.cleanup();
        glfwTerminate();
    }

    private static class CameraBasis {
        Vector3f eye;
        Vector3f forward;
        Vector3f right;
        Vector3f up;
    }

    private CameraBasis getCameraBasis() {
        CameraBasis b = new CameraBasis();

        float yaw = cameraAngleX;
        float pitch = cameraAngleY;
        float r = cameraDistance;

        float ex = (float) (r * Math.cos(pitch) * Math.sin(yaw));
        float ey = (float) (r * Math.sin(pitch));
        float ez = (float) (r * Math.cos(pitch) * Math.cos(yaw));
        b.eye = new Vector3f(ex, ey, ez).add(center);

        Vector3f worldUp = new Vector3f(0, 1, 0);
        b.forward = new Vector3f(center).sub(b.eye).normalize();
        b.right = new Vector3f(b.forward).cross(worldUp).normalize();

        b.up = new Vector3f(b.right).cross(b.forward).normalize();
        if (Math.cos(pitch) < 0) {
            b.up.negate();
        }

        return b;
    }
}
