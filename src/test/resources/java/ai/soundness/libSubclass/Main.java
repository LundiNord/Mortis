public class Main {
    static int n;
    public static void main(String[] args) {
        My l=new My();
        l.add(3);
        if(n==1){
            System.out.println("MARK1");
        }
        if(l.size()==1){
            System.out.println("MARK2");
        }
    }
}
class My extends java.util.ArrayList<Integer>{public boolean add(Integer x){
        Main.n++;
        return super.add(x);
}}
