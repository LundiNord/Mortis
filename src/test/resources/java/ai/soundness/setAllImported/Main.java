import java.util.*;
public class Main {
    public static void main(String[] args) {
        int[] a={1,2};
        Arrays.setAll(a,i->9);
        if(a[1]==9){
            System.out.println("MARK1");
        }
    }
}
