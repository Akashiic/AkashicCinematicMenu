package br.com.redeakashic.cinematic.core;
import java.nio.ByteBuffer;
public final class WindowIdentityTests {
    private static int checks,failures;
    private static void check(boolean ok,String what){checks++;if(!ok){failures++;System.out.println("FAIL "+what);}}
    public static void main(String[] args)throws Exception{
        check("NGZERO 26.?.?".equals(WindowIdentity.TITLE),"title is the owner's literal text");
        int[] sizes=WindowIdentity.sizes();ByteBuffer[] icons=WindowIdentity.icons();
        check(icons.length==sizes.length,"one icon per size");
        for(int i=0;i<sizes.length;i++){
            int n=sizes[i];ByteBuffer b=icons[i];
            check(b.isDirect()&&b.position()==0&&b.remaining()==n*n*4,"buffer "+n);
            check((b.get(3)&255)<128,"rounded corner "+n);
            int c=(n/2*n+n/2)*4,face=n/2*n*4+(n*2/5)*4;
            check((b.get(c+3)&255)==255,"opaque centre "+n);
            check((b.get(face)&255)>(b.get(face+2)&255),"RGBA order: skin and hair are redder than blue "+n);
        }
        System.out.println("RESULT window_identity_checks="+checks+" failures="+failures);
        if(failures>0)System.exit(1);
    }
}
