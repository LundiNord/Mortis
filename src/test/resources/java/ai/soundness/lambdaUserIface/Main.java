public class Main {
    static int n;
    static int call(Op o,int a){
        return o.ap(a);
    }
    public static void main(String[] args) {
        if(call(x->x*2,4)==8){
            System.out.println("MARK1");
        }
        if(call(x->{n=x; return 1;},4)==1){
            System.out.println("MARK2");
        }
        if(n==4){
            System.out.println("MARK3");
        }
    }
}
interface Op{int ap(int a);}
