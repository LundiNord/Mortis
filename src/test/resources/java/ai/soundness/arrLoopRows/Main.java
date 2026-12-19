import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int[][] a=new int[args.length+2][3]; a[1][2]=5; int s=0; for(int[] r:a) for(int x:r) s+=x;
        if(s==5){
            System.out.println("MARK1");
        }
        if(a[0][2]==0){
            System.out.println("MARK2");
        }

    }
}
