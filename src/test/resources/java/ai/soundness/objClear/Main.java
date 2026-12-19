import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
ArrayList<E> a=new ArrayList<>(); a.clear(); a.add(new E()); a.get(0).d=n; for(E x:a){
 if(x.d==0){
        System.out.println("MARK1");
 } else {
        System.out.println("MARK2");
 } }
        if(a.size()==1){
            System.out.println("MARK3");
        }

    }
}
class E{ int d; }