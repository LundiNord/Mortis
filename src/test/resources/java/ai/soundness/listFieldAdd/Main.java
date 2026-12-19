public class Main {
    public static void main(String[] args) {
        D d=new D();
        d.add(3);
        if(d.size()==1){
            System.out.println("MARK1");
        }
        for(int x:d.l){
            System.out.println("MARK2");
        }
    }
}
class D{java.util.List<Integer> l=new java.util.ArrayList<>(); void add(int x){l.add(x);} int size(){return l.size();}}
