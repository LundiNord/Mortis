public class Main {
    public static void main(String[] args) {
        new Z();
        new Z();
        if(Z.all.size()==2){
            System.out.println("MARK1");
        }
        Z.all.get(0).v=5;
        if(Z.all.get(0).v==5){
            System.out.println("MARK2");
        }
    }
}
class Z{static java.util.List<Z> all=new java.util.ArrayList<>(); int v; Z(){
        all.add(this);
}}
