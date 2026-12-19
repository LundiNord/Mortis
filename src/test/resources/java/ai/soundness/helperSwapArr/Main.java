import java.util.*;
import java.util.function.*;
public class Main {
static void sw(int[] x){ int t=x[0]; x[0]=x[1]; x[1]=t; }
    public static void main(String[] args) throws Exception {
int[] a={1,2}; sw(a); int[] b=a.clone(); sw(b);
        if(a[0]==2){
            System.out.println("MARK1");
        }
        if(b[0]==1){
            System.out.println("MARK2");
        }

    }
}
