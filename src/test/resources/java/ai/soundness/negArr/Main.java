import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; try { int[] a=new int[args.length-1]; s=1; } catch(NegativeArraySizeException e){ s=2; }
        if(s==1){
            System.out.println("MARK1");
        }
        if(s==2){
            System.out.println("MARK2");
        }

    }
}
