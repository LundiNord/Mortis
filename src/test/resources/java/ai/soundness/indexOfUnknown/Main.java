import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
List<Integer> l=new ArrayList<>(); int p=n; l.add(p); for(int i=0;i<3;i++){ if(l.indexOf(p)!=-1){
        System.out.println("MARK1");
 } else {
        System.out.println("MARK2");
 l.add(p); } p=(p*7+i)%5; }
        if(l.size()>1){
            System.out.println("MARK3");
        }
        if(l.contains(n+1)){
            System.out.println("MARK4");
        }
        if(!l.contains(n+1)){
            System.out.println("MARK5");
        }

    }
}
