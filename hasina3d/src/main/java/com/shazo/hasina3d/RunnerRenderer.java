package com.shazo.hasina3d;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.nio.*;
import java.util.*;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Fully 3D endless runner: perspective world, lit meshes and an articulated runner. */
public final class RunnerRenderer implements GLSurfaceView.Renderer {
 private int program,ap,an,um,uv,uc,ul;
 private FloatBuffer sphere,cylinder,cube; private int ns,nc;
 private final float[] proj=new float[16],view=new float[16],vp=new float[16],model=new float[16],mvp=new float[16];
 private final Random rng=new Random(91); private final ArrayList<Obstacle> obstacles=new ArrayList<>();
 private volatile int lane=1,state=0,score=0; private float px=0,jump=0,jv=0,slide=0,time=0,speed=11,road=0,last;
 private static final int SKIN=0xffc98d70,HAIR=0xff28201d,GREEN=0xff08784e,RED=0xffe43d47;
 private static final class Obstacle {int lane,type;float z;Obstacle(int l,int t,float z){lane=l;type=t;this.z=z;}}
 public int state(){return state;} public int score(){return score;}
 public void lane(int d){if(state==1)lane=Math.max(0,Math.min(2,lane+d));}
 public void action(int d){if(state!=1){start();return;}if(d>0&&jump<.05f)jv=8.5f;else if(d<0)slide=.8f;}
 public void start(){lane=1;px=0;jump=jv=slide=time=road=0;score=0;speed=11;obstacles.clear();for(int i=0;i<25;i++)obstacles.add(new Obstacle(rng.nextInt(3),rng.nextInt(4),-20-i*9));state=1;}
 @Override public void onSurfaceCreated(GL10 g,EGLConfig c){
  GLES20.glClearColor(.48f,.70f,.78f,1);GLES20.glEnable(GLES20.GL_DEPTH_TEST);GLES20.glDisable(GLES20.GL_CULL_FACE);
  String vs="uniform mat4 uM;uniform mat4 uV;attribute vec3 aP;attribute vec3 aN;varying vec3 n;varying vec3 w;void main(){vec4 q=uM*vec4(aP,1.);w=q.xyz;n=mat3(uM)*aN;gl_Position=uV*vec4(aP,1.);}";
  String fs="precision mediump float;uniform vec4 uC;uniform vec3 uL;varying vec3 n;varying vec3 w;void main(){float d=max(dot(normalize(n),normalize(uL-w)),0.);float k=.32+.68*d;gl_FragColor=vec4(uC.rgb*k,uC.a);}";
  int v=shader(35633,vs),f=shader(35632,fs);program=GLES20.glCreateProgram();GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program);int[] ok={0};GLES20.glGetProgramiv(program,35714,ok,0);if(ok[0]==0)throw new RuntimeException(GLES20.glGetProgramInfoLog(program));
  ap=GLES20.glGetAttribLocation(program,"aP");an=GLES20.glGetAttribLocation(program,"aN");um=GLES20.glGetUniformLocation(program,"uM");uv=GLES20.glGetUniformLocation(program,"uV");uc=GLES20.glGetUniformLocation(program,"uC");ul=GLES20.glGetUniformLocation(program,"uL");
  sphere=sphere(18,24);ns=sphere.capacity()/6;cylinder=cylinder(24);nc=cylinder.capacity()/6;cube=cube();
 }
 private int shader(int t,String s){int x=GLES20.glCreateShader(t);GLES20.glShaderSource(x,s);GLES20.glCompileShader(x);int[]o={0};GLES20.glGetShaderiv(x,35713,o,0);if(o[0]==0)throw new RuntimeException(GLES20.glGetShaderInfoLog(x));return x;}
 private FloatBuffer buffer(float[]a){FloatBuffer b=ByteBuffer.allocateDirect(a.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();b.put(a).position(0);return b;}
 private static float[] arr(ArrayList<Float>a){float[]r=new float[a.size()];for(int i=0;i<r.length;i++)r[i]=a.get(i);return r;}
 private static void tri(ArrayList<Float>a,float[]x,float[]y,float[]z){for(float v:x)a.add(v);for(float v:y)a.add(v);for(float v:z)a.add(v);}
 private FloatBuffer sphere(int r,int s){ArrayList<Float>a=new ArrayList<>();for(int i=0;i<r;i++)for(int j=0;j<s;j++){double p=i*Math.PI/r,q=(i+1)*Math.PI/r,t=j*2*Math.PI/s,u=(j+1)*2*Math.PI/s;tri(a,sp(p,t),sp(q,t),sp(q,u));tri(a,sp(p,t),sp(q,u),sp(p,u));}return buffer(arr(a));}
 private float[] sp(double p,double t){float x=(float)(Math.sin(p)*Math.cos(t)),y=(float)Math.cos(p),z=(float)(Math.sin(p)*Math.sin(t));return new float[]{x,y,z,x,y,z};}
 private FloatBuffer cylinder(int n){ArrayList<Float>a=new ArrayList<>();for(int i=0;i<n;i++){double p=i*2*Math.PI/n,q=(i+1)*2*Math.PI/n;float[]a0=cy(p,0),a1=cy(q,0),b0=cy(p,1),b1=cy(q,1);tri(a,a0,b0,b1);tri(a,a0,b1,a1);}return buffer(arr(a));}
 private float[] cy(double p,float y){float x=(float)Math.cos(p),z=(float)Math.sin(p);return new float[]{x,y,z,x,0,z};}
 private FloatBuffer cube(){
  ArrayList<Float>a=new ArrayList<>();
  quad(a,new float[]{-1,-1,1},new float[]{1,-1,1},new float[]{1,1,1},new float[]{-1,1,1},0,0,1);
  quad(a,new float[]{1,-1,-1},new float[]{-1,-1,-1},new float[]{-1,1,-1},new float[]{1,1,-1},0,0,-1);
  quad(a,new float[]{-1,-1,-1},new float[]{-1,-1,1},new float[]{-1,1,1},new float[]{-1,1,-1},-1,0,0);
  quad(a,new float[]{1,-1,1},new float[]{1,-1,-1},new float[]{1,1,-1},new float[]{1,1,1},1,0,0);
  quad(a,new float[]{-1,1,1},new float[]{1,1,1},new float[]{1,1,-1},new float[]{-1,1,-1},0,1,0);
  quad(a,new float[]{-1,-1,-1},new float[]{1,-1,-1},new float[]{1,-1,1},new float[]{-1,-1,1},0,-1,0);
  return buffer(arr(a));
 }
 private void quad(ArrayList<Float>a,float[]A,float[]B,float[]C,float[]D,float nx,float ny,float nz){
  float[]a0={A[0],A[1],A[2],nx,ny,nz},b0={B[0],B[1],B[2],nx,ny,nz},c0={C[0],C[1],C[2],nx,ny,nz},d0={D[0],D[1],D[2],nx,ny,nz};
  tri(a,a0,b0,c0);tri(a,a0,c0,d0);
 }
 @Override public void onSurfaceChanged(GL10 g,int w,int h){GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(proj,0,56,(float)w/Math.max(1,h),.1f,200);Matrix.setLookAtM(view,0,0,5.2f,11,0,1.1f,-8,0,1,0);Matrix.multiplyMM(vp,0,proj,0,view,0);}
 @Override public void onDrawFrame(GL10 g){float now=System.nanoTime()/1e9f,dt=last==0?.016f:Math.min(.05f,now-last);last=now;GLES20.glClear(16640);if(state==1)update(dt);GLES20.glUseProgram(program);GLES20.glEnableVertexAttribArray(ap);GLES20.glEnableVertexAttribArray(an);GLES20.glUniform3f(ul,-8,16,5);world();for(Obstacle o:obstacles)obstacle(o);person();GLES20.glDisableVertexAttribArray(ap);GLES20.glDisableVertexAttribArray(an);}
 private void update(float d){time+=d;speed=Math.min(20,11+time*.17f);road=(road+speed*d)%4.5f;score+=(int)(speed*d*2.5f);px+=((lane-1)*2.15f-px)*Math.min(1,d*10);if(jump>0||jv>0){jump+=jv*d;jv-=20*d;if(jump<0){jump=jv=0;}}if(slide>0)slide-=d;for(Obstacle o:obstacles){o.z+=speed*d;if(o.z>7){o.z=-210-rng.nextFloat()*55;o.lane=rng.nextInt(3);o.type=rng.nextInt(4);}if(o.lane==lane&&o.z>-.8f&&o.z<.65f){if(o.type==3){score+=25;o.z=-220;}else if(!((o.type==0&&jump>.85f)||(o.type==2&&slide>.1f)))state=2;}}}
 private void world(){box(0,-.25f,-50,7,.35f,120,0xff303d43);box(-3.6f,-.12f,-45,.35f,.2f,110,0xff77888b);box(3.6f,-.12f,-45,.35f,.2f,110,0xff77888b);
  for(int i=0;i<28;i++){float z=-110+i*4.4f+road;box(-1.43f,-.02f,z,.035f,.025f,1.7f,0xffe5dfc1);box(1.43f,-.02f,z,.035f,.025f,1.7f,0xffe5dfc1);}
  for(int i=0;i<38;i++)box(0,-.04f,-110+i*3.1f+(road*.7f)%3.1f,6.3f,.045f,.13f,0xff657276);
  for(int i=0;i<17;i++){float z=-100+i*7.2f,h=5+(i%5)*1.5f;box(-6,h/2,z,2.5f,h,3.2f,0xff31565d);box(6,(h+1)/2,z-2,2.7f,h+1,3.4f,0xff3d6665);for(int r=0;r<4;r++)for(int c=0;c<2;c++){box(-6.7f+c*.9f,.8f+r*1.05f,z+1.62f,.2f,.3f,.03f,0xffffcf82);box(5.3f+c*.9f,.8f+r*1.05f,z-.25f,.2f,.3f,.03f,0xff9adbd1);}}
  box(0,5,-31,8,.25f,.5f,0xffe5ad54);box(-3.8f,2.5f,-31,.18f,5,.22f,0xffd08d43);box(3.8f,2.5f,-31,.18f,5,.22f,0xffd08d43);
  // Trackside palm silhouettes and station lights.
  for(int i=0;i<12;i++){float z=-75+i*9;limb(-8,2,z,0,0xff765b3c,.16f,4);for(int k=0;k<5;k++){float a=k*1.25f;limb(-8+(float)Math.cos(a)*.8f,3.6f,z+(float)Math.sin(a)*.8f,.7f,0xff26734d,.13f,2);}}
 }
 private void obstacle(Obstacle o){float x=(o.lane-1)*2.15f;if(o.type==3){ball(x,1.2f,o.z,.28f,.28f,.14f,0xffffc94e);}else if(o.type==0){box(x,.7f,o.z,1.15f,.7f,.65f,0xffe27b3d);box(x-.48f,.25f,o.z,.1f,.4f,.16f,0xffcbd0ce);box(x+.48f,.25f,o.z,.1f,.4f,.16f,0xffcbd0ce);}else if(o.type==1){box(x,1.4f,o.z,1.6f,2.8f,3.1f,0xffb63f49);box(x,2.1f,o.z+1.56f,1.1f,.7f,.04f,0xff8bd5d5);}else{box(x,1.75f,o.z,1.7f,.2f,.55f,0xffe64b4b);box(x-.7f,1.05f,o.z,.16f,1.3f,.2f,0xffe64b4b);box(x+.7f,1.05f,o.z,.16f,1.3f,.2f,0xffe64b4b);}}
 private void person(){float x=px,y=jump+Math.abs((float)Math.sin(time*13))*.05f,run=(float)Math.sin(time*13);float crouch=slide>0?.55f:1;
  // articulated legs, knees and shoes
  limb(x-.23f,y+.63f,.25f,run*.34f,0xff293239,.16f,.76f);limb(x+.23f,y+.63f,.25f,-run*.34f,0xff293239,.16f,.76f);ball(x-.25f,y+.12f,.52f,.25f,.13f,.4f,0xff292d31);ball(x+.25f,y+.12f,.52f,.25f,.13f,.4f,0xff292d31);
  // draped green sari, pleats, red border and sleeves
  ball(x,y+1.22f,.2f,.59f,.78f*crouch,.38f,GREEN);ball(x,y+.72f,.2f,.51f,.38f,.35f,0xff075d41);
  limb(x+.1f,y+1.54f,.53f,-.58f,RED,.19f,.9f);limb(x-.48f,y+1.52f,.28f,.1f,GREEN,.17f,.7f);limb(x+.5f,y+1.5f,.28f,-.13f,SKIN,.13f,.7f);
  ball(x-.55f,y+.98f,.3f,.14f,.16f,.14f,SKIN);ball(x+.57f,y+.98f,.3f,.14f,.16f,.14f,SKIN);
  limb(x,y+2.03f,.22f,0,SKIN,.14f,.32f);ball(x,y+2.5f,.2f,.46f,.55f,.4f,SKIN);
  // distinctive dark swept hair, side locks and bun
  ball(x,y+2.77f,.19f,.49f,.35f,.42f,HAIR);ball(x-.35f,y+2.5f,.2f,.16f,.4f,.25f,HAIR);ball(x+.35f,y+2.5f,.2f,.16f,.4f,.25f,HAIR);ball(x+.42f,y+2.62f,-.03f,.21f,.22f,.2f,HAIR);
  // facial planes, nose, glasses, eyes and necklace
  ball(x,y+2.47f,.57f,.065f,.11f,.08f,0xffb77a61);box(x,y+2.3f,.62f,.12f,.02f,.02f,0xff713d3b);
  box(x-.18f,y+2.57f,.59f,.17f,.05f,.035f,0xff15191c);box(x+.18f,y+2.57f,.59f,.17f,.05f,.035f,0xff15191c);box(x,y+2.57f,.6f,.07f,.025f,.025f,0xff15191c);
  limb(x-.04f,y+1.52f,.61f,-.58f,0xffffc45d,.035f,.9f);ball(x,y+1.98f,.32f,.13f,.12f,.08f,0xffffd16c);
 }
 private void limb(float x,float y,float z,float angle,int color,float radius,float len){Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.rotateM(model,0,angle*57.2958f,0,0,1);Matrix.translateM(model,0,0,-len*.5f,0);Matrix.scaleM(model,0,radius,len*.5f,radius);draw(cylinder,nc,color);}
 private void ball(float x,float y,float z,float sx,float sy,float sz,int c){Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);draw(sphere,ns,c);}
 private void box(float x,float y,float z,float sx,float sy,float sz,int c){Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);draw(cube,36,c);}
 private void draw(FloatBuffer b,int n,int c){Matrix.multiplyMM(mvp,0,vp,0,model,0);GLES20.glUniformMatrix4fv(um,1,false,model,0);GLES20.glUniformMatrix4fv(uv,1,false,mvp,0);GLES20.glUniform4f(uc,((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f,1);b.position(0);GLES20.glVertexAttribPointer(ap,3,GLES20.GL_FLOAT,false,24,b);b.position(3);GLES20.glVertexAttribPointer(an,3,GLES20.GL_FLOAT,false,24,b);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,n);}
}
