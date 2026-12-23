package com.shazo.hasina3d;
import android.app.Activity;import android.os.Bundle;import android.opengl.GLSurfaceView;import android.view.MotionEvent;import android.view.View;import android.view.WindowManager;
public class GameActivity extends Activity{
 private GLSurfaceView surface;private RunnerRenderer renderer;private float x,y;
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().getDecorView().setSystemUiVisibility(5894|1024|512|4096);surface=new GLSurfaceView(this);surface.setEGLContextClientVersion(2);renderer=new RunnerRenderer();surface.setRenderer(renderer);surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);surface.setOnTouchListener((v,e)->{if(e.getAction()==0){x=e.getX();y=e.getY();return true;}if(e.getAction()==1){float dx=e.getX()-x,dy=e.getY()-y;if(Math.abs(dx)>Math.abs(dy)&&Math.abs(dx)>35)renderer.lane(dx<0?-1:1);else if(Math.abs(dy)>35)renderer.action(dy<0?1:-1);else renderer.start();return true;}return true;});setContentView(surface);}
 @Override protected void onResume(){super.onResume();if(surface!=null)surface.onResume();}@Override protected void onPause(){if(surface!=null)surface.onPause();super.onPause();}
}
