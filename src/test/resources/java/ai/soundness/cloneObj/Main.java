import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P a=new P(); a.x=3; a.q=new int[]{1}; P b=a.copy(); b.x=4; b.q[0]=9;
        if(a.x==3){
            System.out.println("MARK1");
        }
        if(a.q[0]==9){
            System.out.println("MARK2");
        }

    }
}
class P implements Cloneable{ int x; int[] q; P copy(){ try { return (P)clone(); } catch(CloneNotSupportedException e){ return null; } } }