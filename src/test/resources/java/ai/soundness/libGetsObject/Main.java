import java.util.*;
public class Main {
    public static void main(String[] args) {
        Z z=new Z();
        Objects.requireNonNull(z).v=3;
        String s=String.valueOf(z);
        if(z.n==1){
            System.out.println("MARK1");
        }
    }
}
class Z{int v; int n; public String toString(){n++; return "z";}}
