import java.util.*;
public class Main {
    public static void main(String[] args) {
        List<Integer> l=new ArrayList<>();
        l.add(4);
        Integer[] a=new Integer[1];
        l.toArray(a);
        if(a[0]!=null){
            System.out.println("MARK1");
        }
        Integer[] b=l.toArray(new Integer[0]);
        if(b.length==1){
            System.out.println("MARK2");
        }
    }
}
