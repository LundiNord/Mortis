public class Main {
    public static void main(String[] args) {
        V v=new V();
        if(v.s==null){
            System.out.println("MARK1");
        }
        if(v.d==0.0){
            System.out.println("MARK2");
        }
        if(!v.b){
            System.out.println("MARK3");
        }
        if(v.c==0){
            System.out.println("MARK4");
        }
        if(v.a==null){
            System.out.println("MARK5");
        }
        if(v.l==null){
            System.out.println("MARK6");
        }
    }
}
class V{String s; double d; boolean b; char c; int[] a; java.util.List<String> l;}
