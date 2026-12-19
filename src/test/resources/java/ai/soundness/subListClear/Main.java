public class Main {
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        l.add(1);
        l.add(2);
        l.subList(0,1).clear();
        if(l.size()==1){
            System.out.println("MARK1");
        }
        if(l.get(0)==2){
            System.out.println("MARK2");
        }
    }
}
