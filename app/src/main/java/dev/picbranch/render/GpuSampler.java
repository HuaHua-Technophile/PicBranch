package dev.picbranch.render;

import android.graphics.*;
import android.annotation.TargetApi;

/** AGSL is loaded only on Android 13+. Bitmap coordinates use pixel centres at n+0.5. */
@TargetApi(33)
final class GpuSampler {
    private Bitmap last;
    private String kind,lastFilter;
    private int lastGamma;
    private RuntimeShader shader;
    private static String source(String sampling) {
        String sample;
        if("linear".equals(sampling)) sample="float4 sampleAt(float2 p){return src.eval(p);}";
        else {
            boolean lanczos="lanczos".equals(sampling);
            int start=lanczos?-2:-1,end=lanczos?3:2;
            String weight=lanczos ?
                    "float weight(float x){x=abs(x); if(x<0.0001)return 1.; if(x>=3.)return 0.; float z=3.14159265*x;return 3.*sin(z)*sin(z/3.)/(z*z);}" :
                    "float weight(float x){x=abs(x);if(x<1.)return (1.5*x-2.5)*x*x+1.;if(x<2.)return ((-0.5*x+2.5)*x-4.)*x+2.;return 0.;}";
            sample=weight+"float4 sampleAt(float2 p){float2 cell=floor(p-0.5)+0.5;float4 acc=float4(0);float sum=0.;"
                    +"for(int y="+start+"; y<="+end+";y++){for(int x="+start+";x<="+end+";x++){"
                    +"float2 at=cell+float2(float(x),float(y));float w=weight(at.x-p.x)*weight(at.y-p.y);"
                    +"acc+=float4(src.eval(at))*w;sum+=w;}}return acc/max(sum,0.0001);}";
        }
        return "uniform shader src;uniform float inverseGamma;uniform float mode;"
                +sample+"float3 straight(float4 v,float3 fallback){return v.a>0.001?v.rgb/v.a:fallback;}"
                +"half4 main(float2 p){float4 c=sampleAt(p);float a=clamp(c.a,0.,1.);if(a<0.001)return half4(0);"
                +"float3 rgb=straight(c,float3(0));if(mode>1.5){float3 near=straight(src.eval(p+float2(-1,0)),rgb)"
                +"+straight(src.eval(p+float2(1,0)),rgb)+straight(src.eval(p+float2(0,-1)),rgb)+straight(src.eval(p+float2(0,1)),rgb);"
                +"rgb+=0.4*(4.*rgb-near);}rgb=clamp(rgb,0.,1.);if(mode>0.5)rgb=mix(rgb,sqrt(rgb),0.45);"
                +"rgb=pow(rgb,float3(inverseGamma));return half4(rgb*a,a);}";
    }
    Shader get(Bitmap bitmap,String type,int gamma,String filter){
        if(shader==null || !type.equals(kind)){
            shader=new RuntimeShader(source(type));kind=type;last=null;
        }
        if(last!=bitmap){
            BitmapShader texture=new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            texture.setFilterMode("linear".equals(type)?BitmapShader.FILTER_MODE_LINEAR:BitmapShader.FILTER_MODE_NEAREST);
            shader.setInputShader("src",texture);last=bitmap;
        }else if(gamma==lastGamma && filter.equals(lastFilter))return shader;
        shader.setFloatUniform("inverseGamma",100f/gamma);
        shader.setFloatUniform("mode","sharp".equals(filter)?2f:"light".equals(filter)?1f:0f);
        lastGamma=gamma;lastFilter=filter;
        return shader;
    }
    void clear(){last=null;shader=null;kind=null;}
}
