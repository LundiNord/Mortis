import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Map<Integer,List<Integer>> g=new HashMap<>(); g.put(0,List.of(1,2)); g.put(1,List.of(3)); g.put(2,List.of(3)); g.put(3,List.of()); Deque<Integer> q=new ArrayDeque<>(); Set<Integer> s=new LinkedHashSet<>(); q.add(0); while(!q.isEmpty()){ int x=q.poll(); if(!s.add(x)) continue; q.addAll(g.get(x)); }
        if(s.size()==4){
            System.out.println("MARK1");
        }
        if(q.isEmpty()){
            System.out.println("MARK2");
        }

    }
}
