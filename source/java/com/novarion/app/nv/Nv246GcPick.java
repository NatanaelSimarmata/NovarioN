package com.novarion.app.nv;
import android.app.Activity;import android.app.Fragment;import android.content.Intent;import android.net.Uri;import android.util.Log;
/** 1.23 Chat Global media picker (headless fragment, no manifest change). */
public final class Nv246GcPick extends Fragment{
 public interface Cb{void on(Uri u,String mime);}
 static volatile Cb CB;static volatile String TYPE;
 public Nv246GcPick(){}
 static void pick(Activity a,String type,Cb cb){try{CB=cb;TYPE=type;android.app.FragmentManager fm=a.getFragmentManager();Fragment old=fm.findFragmentByTag("nv246pick");if(old!=null)fm.beginTransaction().remove(old).commitAllowingStateLoss();fm.beginTransaction().add(new Nv246GcPick(),"nv246pick").commitAllowingStateLoss();}catch(Throwable t){Log.w(NvCtx.TAG,"246 pick",t);}}
 @Override public void onCreate(android.os.Bundle b){super.onCreate(b);if(b!=null)return;try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(TYPE);startActivityForResult(i,0x246);}catch(Throwable t){done();}}
 @Override public void onActivityResult(int rq,int res,Intent data){super.onActivityResult(rq,res,data);Cb cb=CB;CB=null;Uri u=data==null?null:data.getData();String mime=null;try{if(u!=null&&getActivity()!=null)mime=getActivity().getContentResolver().getType(u);}catch(Throwable ignored){}done();if(rq==0x246&&res==Activity.RESULT_OK&&u!=null&&cb!=null)cb.on(u,mime);}
 void done(){try{getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();}catch(Throwable ignored){}}
}
