import java.util.*;
import java.util.function.*;
public class Main {
static int n; static void h(int k,int a,int b,int c){ if(k==0) return; h(k-1,a,c,b); n++; h(k-1,c,b,a); }
    public static void main(String[] args) throws Exception {
h(3,0,1,2);
        if(n==7){
            System.out.println("MARK1");
        }

    }
}
