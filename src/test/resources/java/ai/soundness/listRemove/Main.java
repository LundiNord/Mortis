public class Main {
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        l.add(5);
        l.add(6);
        l.remove(0);
        if(l.get(0)==6){
            System.out.println("MARK1");
        }
        if(l.size()==1){
            System.out.println("MARK2");
        }
    }
}
