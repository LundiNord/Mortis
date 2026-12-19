import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int[][] a=new int[2][2]; int[] r=a[0]; a[1]=r; r[1]=4;
        if(a[1][1]==4){
            System.out.println("MARK1");
        }
        if(a[0][1]==4){
            System.out.println("MARK2");
        }

    }
}
