public class Main {
    public static void main(String[] args) {
        java.util.List<Z> l=new java.util.ArrayList<>();
        l.add(new Z(2));
        l.add(new Z(1));
        java.util.Collections.sort(l);
        if(Z.n>0){
            System.out.println("MARK1");
        }
        if(l.get(0).v==1){
            System.out.println("MARK2");
        }
    }
}
class Z implements Comparable<Z>{
    static int n;
    int v;
    Z(int v){this.v=v;}
    public int compareTo(Z o){
        n++;
        return v-o.v;
    }
}
