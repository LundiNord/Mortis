import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
St<String> s=new St<>(); s.push("a"); s.push("b");
        if(s.pop().equals("b")){
            System.out.println("MARK1");
        }
        if(s.n==1){
            System.out.println("MARK2");
        }

    }
}
class St<T>{ Object[] a=new Object[2]; int n; void push(T t){ if(n==a.length) a=Arrays.copyOf(a,n*2); a[n++]=t; } @SuppressWarnings("unchecked") T pop(){ return (T)a[--n]; } }