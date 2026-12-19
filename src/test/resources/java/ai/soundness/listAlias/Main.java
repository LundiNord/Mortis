public class Main {
    static void add(java.util.List<Integer> l){
        l.add(1);
    }
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        add(l);
        if(l.size()==1){
            System.out.println("MARK1");
        }
        if(!l.isEmpty()){
            System.out.println("MARK2");
        }
    }
}
