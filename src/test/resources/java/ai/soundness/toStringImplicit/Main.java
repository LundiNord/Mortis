public class Main {
    public static void main(String[] args) {
        Z z=new Z();
        String s=""+z;
        if(z.n==1){
            System.out.println("MARK1");
        }
        if(s.equals("zz")){
            System.out.println("MARK2");
        }
    }
}
class Z{int n; public String toString(){n++; return "zz";}}
