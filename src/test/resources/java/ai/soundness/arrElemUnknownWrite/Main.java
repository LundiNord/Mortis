public class Main {
    public static void main(String[] args) {
        B[] a=new B[3];
        B b=new B();
        a[0]=b;
        a[1]=new B();
        a[2]=new B();
        a[args.length%3].v=5;
        if(b.v==5){
            System.out.println("MARK1");
        }
        if(a[0].v==0){
            System.out.println("MARK2");
        }
        if(a[1].v==5){
            System.out.println("MARK3");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
