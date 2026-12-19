import java.util.*;
public class Main {
    public static void main(String[] args) {
        List<Integer> l=new ArrayList<>(List.of(3,1,2));
        Collections.sort(l);
        if(l.get(0)==1){
            System.out.println("MARK1");
        }
        Collections.shuffle(l);
        if(l.size()==3){
            System.out.println("MARK2");
        }
        Collections.fill(l,7);
        if(l.get(2)==7){
            System.out.println("MARK3");
        }
    }
}
