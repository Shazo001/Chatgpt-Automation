package com.shazo.hasinarunner;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Random;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GameRenderer implements GLSurfaceView.Renderer {
    public static final int READY = 0, RUNNING = 1, OVER = 2;
    private volatile int state = READY;
    private volatile int score = 0, coins = 0;
    private int program, aPosition, uMvp, uColor;
    private final Context context;
    private int textureProgram, texPosition, texCoord, texMvp, texSampler, hasinaTexture;
    private boolean textureReady = false;
    private FloatBuffer spriteBuffer;
    private FloatBuffer cubeBuffer, sphereBuffer;
    private int cubeCount, sphereCount;
    private final float[] projection = new float[16], view = new float[16], vp = new float[16];
    private final float[] model = new float[16], mvp = new float[16];
    private final ArrayList<Entity> entities = new ArrayList<>();
    private final Random random = new Random(73);
    private int lane = 1;
    private float playerX = 0, playerY = 0, jumpVelocity = 0, slideTimer = 0;
    private float speed = 10f, elapsed = 0, lastFrame = 0, roadOffset = 0;
    private int distancePoints = 0;

    private static class Entity {
        int lane, type;
        float z;
        boolean active = true;
        Entity(int lane, int type, float z) { this.lane=lane; this.type=type; this.z=z; }
    }

    public GameRenderer(Context context) { this.context = context.getApplicationContext(); }

    public int getState() { return state; }
    public int getScore() { return score; }
    public int getCoins() { return coins; }

    public void moveLeft() { if (state == RUNNING) lane = Math.max(0, lane - 1); }
    public void moveRight() { if (state == RUNNING) lane = Math.min(2, lane + 1); }
    public void jump() {
        if (state == RUNNING && playerY <= 0.02f && slideTimer <= 0) jumpVelocity = 8.2f;
        else if (state != RUNNING) startGame();
    }
    public void slide() { if (state == RUNNING && playerY < 0.1f) slideTimer = 0.78f; }
    public void tap() { if (state != RUNNING) startGame(); else jump(); }

    private void startGame() {
        lane = 1; playerX = 0; playerY = 0; jumpVelocity = 0; slideTimer = 0;
        elapsed = 0; speed = 10f; roadOffset = 0; distancePoints = 0; score = 0; coins = 0;
        entities.clear();
        float z = -19f;
        for (int i=0;i<22;i++) {
            int type = (i % 4 == 0) ? 3 : random.nextInt(3);
            entities.add(new Entity(random.nextInt(3), type, z));
            z -= 5.3f + random.nextFloat()*3.4f;
        }
        state = RUNNING;
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.035f,0.11f,0.15f,1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        String vertex =
            "uniform mat4 uMvp; attribute vec3 aPosition; void main(){ gl_Position=uMvp*vec4(aPosition,1.0); }";
        String fragment =
            "precision mediump float; uniform vec4 uColor; void main(){ gl_FragColor=uColor; }";
        int vs = compile(GLES20.GL_VERTEX_SHADER, vertex);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, fragment);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vs); GLES20.glAttachShader(program, fs);
        GLES20.glLinkProgram(program);
        aPosition = GLES20.glGetAttribLocation(program, "aPosition");
        uMvp = GLES20.glGetUniformLocation(program, "uMvp");
        uColor = GLES20.glGetUniformLocation(program, "uColor");
        cubeBuffer = buffer(makeCube());
        sphereBuffer = buffer(makeSphere(12,16));
        cubeCount = 36;
        sphereCount = sphereBuffer.capacity()/3;
        try {
            String texturedVertex =
                "uniform mat4 uMvp; attribute vec3 aPosition; attribute vec2 aTexCoord; varying vec2 vTexCoord; " +
                "void main(){ gl_Position=uMvp*vec4(aPosition,1.0); vTexCoord=aTexCoord; }";
            String texturedFragment =
                "precision mediump float; uniform sampler2D uTexture; varying vec2 vTexCoord; " +
                "void main(){ gl_FragColor=texture2D(uTexture,vTexCoord); }";
            int tvs = compile(GLES20.GL_VERTEX_SHADER, texturedVertex);
            int tfs = compile(GLES20.GL_FRAGMENT_SHADER, texturedFragment);
            textureProgram = GLES20.glCreateProgram();
            GLES20.glAttachShader(textureProgram, tvs);
            GLES20.glAttachShader(textureProgram, tfs);
            GLES20.glLinkProgram(textureProgram);
            int[] linked = new int[1];
            GLES20.glGetProgramiv(textureProgram, GLES20.GL_LINK_STATUS, linked, 0);
            if (linked[0] == 0) throw new RuntimeException("Texture shader link failed: " + GLES20.glGetProgramInfoLog(textureProgram));
            texPosition = GLES20.glGetAttribLocation(textureProgram, "aPosition");
            texCoord = GLES20.glGetAttribLocation(textureProgram, "aTexCoord");
            texMvp = GLES20.glGetUniformLocation(textureProgram, "uMvp");
            texSampler = GLES20.glGetUniformLocation(textureProgram, "uTexture");
            spriteBuffer = buffer(new float[]{
                -0.88f,0f,0f, 0f,1f,
                 0.88f,0f,0f, 1f,1f,
                -0.88f,2.75f,0f, 0f,0f,
                 0.88f,2.75f,0f, 1f,0f
            });
            int[] textures = new int[1];
            GLES20.glGenTextures(1, textures, 0);
            hasinaTexture = textures[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, hasinaTexture);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            Bitmap character = BitmapFactory.decodeResource(context.getResources(), R.drawable.hasina_runner);
            if (character == null) throw new RuntimeException("Character image could not be decoded");
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, character, 0);
            character.recycle();
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
            textureReady = true;
        } catch (RuntimeException textureError) {
            textureReady = false;
            android.util.Log.e("HasinaRunner", "Character texture unavailable; using safe fallback", textureError);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
            if (textureProgram != 0) {
                GLES20.glDeleteProgram(textureProgram);
                textureProgram = 0;
            }
        }
        lastFrame = 0;
    }

    private int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source); GLES20.glCompileShader(shader);
        int[] ok = new int[1]; GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("Shader compile failed: " + GLES20.glGetShaderInfoLog(shader));
        return shader;
    }

    private FloatBuffer buffer(float[] values) {
        FloatBuffer b = ByteBuffer.allocateDirect(values.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(values).position(0); return b;
    }

    private float[] makeCube() {
        float[] p = {
            -0.5f,-0.5f,0.5f, 0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, -0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f,
            0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,0.5f,-0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f,-0.5f,0.5f, -0.5f,0.5f,0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,0.5f, -0.5f,0.5f,-0.5f,
            0.5f,-0.5f,0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f, 0.5f,-0.5f,0.5f, 0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f,
            -0.5f,0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f,
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,0.5f
        };
        return p;
    }

    private float[] makeSphere(int rings, int slices) {
        ArrayList<Float> v = new ArrayList<>();
        for (int i=0;i<rings;i++) {
            double a1 = Math.PI*i/rings, a2 = Math.PI*(i+1)/rings;
            for (int j=0;j<slices;j++) {
                double b1 = 2*Math.PI*j/slices, b2 = 2*Math.PI*(j+1)/slices;
                addTri(v, point(a1,b1), point(a2,b1), point(a2,b2));
                addTri(v, point(a1,b1), point(a2,b2), point(a1,b2));
            }
        }
        float[] out = new float[v.size()];
        for (int i=0;i<out.length;i++) out[i]=v.get(i);
        return out;
    }
    private float[] point(double a,double b) {
        return new float[]{(float)(Math.sin(a)*Math.cos(b)),(float)Math.cos(a),(float)(Math.sin(a)*Math.sin(b))};
    }
    private void addTri(ArrayList<Float> out,float[] a,float[] b,float[] c) {
        for(float x:a)out.add(x); for(float x:b)out.add(x); for(float x:c)out.add(x);
    }

    @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0,0,width,height);
        Matrix.perspectiveM(projection,0,58f,(float)width/Math.max(1,height),0.1f,140f);
        Matrix.setLookAtM(view,0,0f,5.2f,10.5f,0f,1.0f,-10f,0f,1f,0f);
        Matrix.multiplyMM(vp,0,projection,0,view,0);
    }

    @Override public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        float now = System.nanoTime()/1000000000f;
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, now-lastFrame);
        lastFrame = now;
        if (state == RUNNING) update(dt);
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(aPosition);
        drawWorld();
        drawEntities();
        drawHasinaSprite();
        GLES20.glDisableVertexAttribArray(aPosition);
    }

    private void update(float dt) {
        elapsed += dt;
        speed = Math.min(19f, 10f + elapsed*0.16f);
        distancePoints += (int)(speed*dt*2.1f);
        score = distancePoints + coins*25;
        roadOffset = (roadOffset + speed*dt) % 4.2f;
        float targetX = (lane-1)*1.75f;
        playerX += (targetX-playerX)*Math.min(1f,dt*12f);
        if (jumpVelocity != 0 || playerY > 0) {
            playerY += jumpVelocity*dt;
            jumpVelocity -= 19f*dt;
            if (playerY < 0) { playerY=0; jumpVelocity=0; }
        }
        if (slideTimer > 0) slideTimer -= dt;
        for (Entity e : entities) {
            e.z += speed*dt;
            if (e.z > 8f) {
                e.z = -(65f + random.nextFloat()*42f);
                e.lane = random.nextInt(3);
                e.type = random.nextInt(4);
                e.active = true;
            }
            if (e.active && e.lane == lane && e.z > -0.9f && e.z < 0.85f) {
                if (e.type == 3) {
                    coins++;
                    e.active = false;
                    score = distancePoints + coins*25;
                } else {
                    boolean safe = (e.type == 0 && playerY > 0.8f) || (e.type == 2 && slideTimer > 0.12f);
                    if (!safe) { state = OVER; score = distancePoints + coins*25; }
                    e.active = false;
                }
            }
        }
    }

    private void drawWorld() {
        // Endless dark track and shoulders.
        drawCube(0,-0.22f,-35f,6.2f,0.35f,86f,0xff252f35);
        drawCube(-3.35f,-0.12f,-35f,0.48f,0.24f,86f,0xff53636a);
        drawCube(3.35f,-0.12f,-35f,0.48f,0.24f,86f,0xff53636a);

        // Dashed lane guides flow toward the player.
        for (int i=0;i<19;i++) {
            float z = -78f + i*4.6f + roadOffset;
            drawCube(-1.16f,-0.015f,z,0.045f,0.025f,1.9f,0xff8d9a9d);
            drawCube(1.16f,-0.015f,z,0.045f,0.025f,1.9f,0xff8d9a9d);
        }
        // Sleeper bars add a metro-track rhythm.
        for (int i=0;i<28;i++) {
            float z = -76f + i*3.0f + (roadOffset*0.72f)%3.0f;
            drawCube(0,-0.02f,z,5.6f,0.055f,0.12f,0xff48555c);
        }

        // Stylised Dhaka skyline, repeating on both sides.
        for (int i=0;i<13;i++) {
            float z = -68f + i*5.5f;
            float h1 = 4.0f + (i%4)*1.6f;
            float h2 = 5.0f + ((i+2)%5)*1.35f;
            drawCube(-5.0f,h1*0.5f-0.2f,z,2.2f,h1,2.6f,0xff24434a);
            drawCube(5.0f,h2*0.5f-0.2f,z-1.8f,2.2f,h2,2.9f,0xff294b50);
            for (int row=0;row<3;row++) {
                for (int col=0;col<2;col++) {
                    float wy = 0.7f + row*1.05f;
                    drawCube(-5.45f+col*0.72f,wy,z+1.31f,0.22f,0.34f,0.035f,0xffe8b66c);
                    drawCube(4.55f+col*0.72f,wy,z-0.32f,0.22f,0.34f,0.035f,0xff77d5c7);
                }
            }
        }
        // Distant station canopy.
        drawCube(0,5.0f,-27f,7.9f,0.22f,0.42f,0xffe4a54c);
        drawCube(-3.75f,2.7f,-27f,0.18f,4.7f,0.22f,0xffcf8a38);
        drawCube(3.75f,2.7f,-27f,0.18f,4.7f,0.22f,0xffcf8a38);
    }

    private void drawEntities() {
        for (Entity e : entities) {
            if (!e.active) continue;
            float x = (e.lane-1)*1.75f;
            if (e.type == 3) {
                drawSphere(x,1.05f,e.z,0.28f,0.28f,0.12f,0xffffc83d);
                drawSphere(x,1.05f,e.z+0.03f,0.14f,0.14f,0.06f,0xffffeb9a);
            } else if (e.type == 0) {
                drawCube(x,0.62f,e.z,1.35f,0.72f,0.5f,0xffef7a35);
                drawCube(x-0.48f,0.25f,e.z,0.12f,0.5f,0.16f,0xffd9dfe0);
                drawCube(x+0.48f,0.25f,e.z,0.12f,0.5f,0.16f,0xffd9dfe0);
                drawCube(x,0.66f,e.z+0.27f,0.42f,0.15f,0.035f,0xffffd17a);
            } else if (e.type == 1) {
                drawCube(x,1.45f,e.z,1.55f,2.75f,3.2f,0xffb83e48);
                drawCube(x,2.08f,e.z+1.62f,1.12f,0.78f,0.035f,0xff7ed1d1);
                drawCube(x-0.52f,2.08f,e.z+1.65f,0.06f,0.82f,0.05f,0xffe5f7eb);
                drawCube(x+0.52f,2.08f,e.z+1.65f,0.06f,0.82f,0.05f,0xffe5f7eb);
                drawCube(x,0.35f,e.z+1.66f,0.65f,0.12f,0.05f,0xffe6c16e);
            } else {
                drawCube(x,1.62f,e.z,1.65f,0.22f,0.48f,0xffe2494b);
                drawCube(x-0.68f,1.05f,e.z,0.16f,1.35f,0.18f,0xffe2494b);
                drawCube(x+0.68f,1.05f,e.z,0.16f,1.35f,0.18f,0xffe2494b);
                drawCube(x,1.62f,e.z+0.27f,0.48f,0.08f,0.04f,0xffffd1a0);
            }
        }
    }

    private void drawHasinaSprite() {
        if (!textureReady || textureProgram == 0 || spriteBuffer == null) {
            float bobFallback = (state == RUNNING) ? (float)Math.sin(elapsed*13f)*0.04f : 0f;
            float xFallback = playerX;
            drawCube(xFallback,0.88f+bobFallback,0.30f,0.82f,1.35f,0.42f,0xff287b54);
            drawSphere(xFallback,1.78f+bobFallback,0.30f,0.43f,0.48f,0.38f,0xffd7a27d);
            drawSphere(xFallback,2.03f+bobFallback,0.32f,0.43f,0.24f,0.39f,0xff25201d);
            drawCube(xFallback,1.79f+bobFallback,0.70f,0.46f,0.07f,0.04f,0xff171717);
            return;
        }
        float bob = (state == RUNNING && playerY < 0.1f) ? (float)Math.sin(elapsed*13f)*0.045f : 0f;
        float crouch = slideTimer > 0 ? 0.72f : 1f;
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,playerX,playerY + bob + (slideTimer > 0 ? 0.02f : 0f),0.30f);
        Matrix.scaleM(model,0,1f,crouch,1f);
        Matrix.multiplyMM(mvp,0,vp,0,model,0);
        GLES20.glUseProgram(textureProgram);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDepthMask(false);
        GLES20.glUniformMatrix4fv(texMvp,1,false,mvp,0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,hasinaTexture);
        GLES20.glUniform1i(texSampler,0);
        GLES20.glEnableVertexAttribArray(texPosition);
        GLES20.glEnableVertexAttribArray(texCoord);
        FloatBuffer positions = spriteBuffer.duplicate();
        positions.position(0);
        GLES20.glVertexAttribPointer(texPosition,3,GLES20.GL_FLOAT,false,20,positions);
        FloatBuffer uvs = spriteBuffer.duplicate();
        uvs.position(3);
        GLES20.glVertexAttribPointer(texCoord,2,GLES20.GL_FLOAT,false,20,uvs);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);
        GLES20.glDisableVertexAttribArray(texPosition);
        GLES20.glDisableVertexAttribArray(texCoord);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,0);
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glUseProgram(program);
    }

    private void drawCube(float x,float y,float z,float sx,float sy,float sz,int color) {
        draw(cubeBuffer,cubeCount,x,y,z,sx,sy,sz,color,false);
    }
    private void drawSphere(float x,float y,float z,float sx,float sy,float sz,int color) {
        draw(sphereBuffer,sphereCount,x,y,z,sx,sy,sz,color,true);
    }
    private void draw(FloatBuffer buf,int count,float x,float y,float z,float sx,float sy,float sz,int color,boolean sphere) {
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,x,y,z);
        Matrix.scaleM(model,0,sx,sy,sz);
        Matrix.multiplyMM(mvp,0,vp,0,model,0);
        GLES20.glUniformMatrix4fv(uMvp,1,false,mvp,0);
        GLES20.glUniform4f(uColor,((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,1f);
        buf.position(0);
        GLES20.glVertexAttribPointer(aPosition,3,GLES20.GL_FLOAT,false,0,buf);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,count);
    }
}
