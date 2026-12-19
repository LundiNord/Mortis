import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
ArrayList<int[]> a=new ArrayList<>(); a.clear(); a.add(new int[]{n}); for(int[] x:a){
 if(x[0]==0){
        System.out.println("MARK1");
 } else {
        System.out.println("MARK2");
 } }
        if(a.size()==1){
            System.out.println("MARK3");
        }

    }
}
