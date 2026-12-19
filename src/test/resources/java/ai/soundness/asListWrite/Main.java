public class Main {
    public static void main(String[] args) {
        Integer[] a={1,2};
        java.util.Arrays.asList(a).set(0,9);
        if(a[0]==9){
            System.out.println("MARK1");
        }
        B b=new B();
        java.util.Arrays.asList(b,new B()).get(0).v=3;
        if(b.v==3){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
